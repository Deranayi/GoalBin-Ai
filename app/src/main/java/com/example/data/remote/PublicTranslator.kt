package com.example.data.remote

import android.util.Log
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Reliable zero-API-key real HTTP translation fallback service.
 * Used whenever Firebase AI Logic (Gemini) is unavailable, blocked, rate-limited,
 * or fails App Check attestation on sideloaded/release APKs.
 *
 * Endpoints:
 * 1. Google Translate public GTX endpoint (supports fa, ckb, en natively)
 * 2. MyMemory public translation API (secondary fallback)
 */
object PublicTranslator {
    private const val TAG = "PublicTranslator"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun countArabicScript(text: String): Int =
        text.count {
            it in '\u0600'..'\u06FF' ||
                it in '\u0750'..'\u077F' ||
                it in '\uFB50'..'\uFDFF' ||
                it in '\uFE70'..'\uFEFF'
        }

    fun countLatinLetters(text: String): Int =
        text.count { it in 'a'..'z' || it in 'A'..'Z' }

    fun isInTargetScript(source: String, translated: String, target: AppLanguage): Boolean {
        val dst = translated.trim()
        if (dst.isBlank()) return false
        val src = source.trim()
        val srcArabic = countArabicScript(src)
        val dstArabic = countArabicScript(dst)
        val srcLatin = countLatinLetters(src)
        val dstLatin = countLatinLetters(dst)

        return when (target) {
            AppLanguage.PERSIAN, AppLanguage.SORANI -> when {
                // Already numeric / tiny acronym
                srcLatin < 4 && srcArabic == 0 -> true
                // Source is Latin prose -> translation must contain Arabic/Persian script
                srcLatin >= 8 && srcArabic < 4 -> dstArabic >= 3 && dst != src
                srcLatin >= 4 && srcArabic == 0 -> dstArabic >= 2
                // Source is already Arabic/Persian/Sorani script -> accept non-blank
                else -> dstArabic > 0
            }
            AppLanguage.ENGLISH -> when {
                srcArabic >= 8 -> dstLatin >= 5 && dstArabic <= (srcArabic / 2)
                srcArabic >= 3 -> dstLatin >= 2 && dstArabic < srcArabic
                else -> dstLatin > 0 || srcLatin == 0
            }
        }
    }

    private fun googleTargetCode(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> "en"
        AppLanguage.PERSIAN -> "fa"
        AppLanguage.SORANI -> "ckb"
    }

    private fun detectSourceCode(text: String, target: AppLanguage): String {
        val arabic = countArabicScript(text)
        val latin = countLatinLetters(text)
        return when {
            arabic > latin -> if (target == AppLanguage.PERSIAN) "ckb" else "fa"
            else -> "en"
        }
    }

    suspend fun translateText(text: String, target: AppLanguage): String? = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext ""
        if (trimmed.length <= 2) return@withContext trimmed

        // Split long texts cleanly into <= 450-char chunks so public endpoints never truncate
        val chunks = splitIntoChunks(trimmed, maxLen = 450)
        val gtxParts = mutableListOf<String>()
        var gtxOk = true
        for (chunk in chunks) {
            val res = translateViaGoogleGtx(chunk, target)
            if (res.isNullOrBlank()) {
                gtxOk = false
                break
            }
            gtxParts.add(res)
        }
        if (gtxOk && gtxParts.isNotEmpty()) {
            val joined = gtxParts.joinToString("\n").trim()
            if (isInTargetScript(trimmed, joined, target)) {
                return@withContext joined
            }
            Log.w(TAG, "GTX output failed script check for ${target.code}")
        }

        // Secondary fallback: MyMemory public API
        val mmParts = mutableListOf<String>()
        var mmOk = true
        for (chunk in chunks) {
            val res = translateViaMyMemory(chunk, target)
            if (res.isNullOrBlank()) {
                mmOk = false
                break
            }
            mmParts.add(res)
        }
        if (mmOk && mmParts.isNotEmpty()) {
            val joined = mmParts.joinToString("\n").trim()
            if (isInTargetScript(trimmed, joined, target)) {
                return@withContext joined
            }
            Log.w(TAG, "MyMemory output failed script check for ${target.code}")
        }
        null
    }

    suspend fun translateBatch(
        items: Map<String, String>,
        target: AppLanguage
    ): Map<String, String> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext emptyMap()
        val result = linkedMapOf<String, String>()
        // Translate in bounded parallel waves of 4 to stay fast & respectful to public endpoints
        items.entries.chunked(4).forEach { wave ->
            val pairs = coroutineScope {
                wave.map { (key, value) ->
                    async {
                        val tr = runCatching { translateText(value, target) }.getOrNull()
                        if (!tr.isNullOrBlank() && isInTargetScript(value, tr, target)) {
                            key to tr
                        } else null
                    }
                }.awaitAll().filterNotNull()
            }
            pairs.forEach { (k, v) -> result[k] = v }
        }
        result
    }

    private fun translateViaGoogleGtx(chunk: String, target: AppLanguage): String? {
        return try {
            val encoded = URLEncoder.encode(chunk, "UTF-8")
            val tl = googleTargetCode(target)
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$tl&dt=t&q=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android) GoalBinAI/1.0")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "GTX HTTP ${resp.code} for tl=$tl")
                    return null
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val root = JSONArray(body)
                val sentences = root.optJSONArray(0) ?: return null
                val sb = StringBuilder()
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i)?.optString(0)
                    if (!seg.isNullOrEmpty()) sb.append(seg)
                }
                sb.toString().trim().takeIf { it.isNotBlank() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "GTX request failed: ${e.message}")
            null
        }
    }

    private fun translateViaMyMemory(chunk: String, target: AppLanguage): String? {
        return try {
            val encoded = URLEncoder.encode(chunk, "UTF-8")
            val sl = detectSourceCode(chunk, target)
            val tl = googleTargetCode(target)
            if (sl == tl) return chunk
            val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$sl|$tl"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "GoalBinAI/1.0 (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "MyMemory HTTP ${resp.code} for $sl|$tl")
                    return null
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val status = json.optInt("responseStatus", 200)
                if (status != 200) return null
                val translated = json.optJSONObject("responseData")?.optString("translatedText")?.trim()
                translated?.takeIf {
                    it.isNotBlank() && !it.startsWith("MYMEMORY WARNING", ignoreCase = true)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MyMemory request failed: ${e.message}")
            null
        }
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val out = mutableListOf<String>()
        val paragraphs = text.split("\n")
        val current = StringBuilder()
        for (p in paragraphs) {
            if (p.length > maxLen) {
                if (current.isNotEmpty()) {
                    out.add(current.toString())
                    current.clear()
                }
                var idx = 0
                while (idx < p.length) {
                    val end = (idx + maxLen).coerceAtMost(p.length)
                    val cut = if (end < p.length) {
                        val sp = p.lastIndexOf(' ', end)
                        if (sp > idx + maxLen / 2) sp else end
                    } else end
                    out.add(p.substring(idx, cut).trim())
                    idx = cut
                    while (idx < p.length && p[idx] == ' ') idx++
                }
            } else {
                val extra = if (current.isEmpty()) 0 else 1
                if (current.length + extra + p.length > maxLen) {
                    out.add(current.toString())
                    current.clear()
                }
                if (current.isNotEmpty()) current.append('\n')
                current.append(p)
            }
        }
        if (current.isNotEmpty()) out.add(current.toString())
        return out.filter { it.isNotBlank() }
    }
}
