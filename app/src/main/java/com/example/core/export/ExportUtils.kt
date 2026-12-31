package com.example.core.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.stringsFor
import com.example.domain.model.BettingSlip
import java.io.File
import java.io.FileOutputStream

object ExportUtils {
    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun exportReportPdf(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        sections: List<Pair<String, List<String>>>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${fileName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#080E1A") }
        val accentPaint = Paint().apply { color = Color.parseColor("#10B981") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 10.5f
        }

        fun paintHeader(c: Canvas, isFirst: Boolean) {
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
            c.drawRect(0f, 0f, pageWidth.toFloat(), 6f, accentPaint)
            if (isFirst) {
                c.drawText("GoalBin AI", 36f, 42f, headerPaint)
                c.drawText(title, 36f, 68f, titlePaint)
                c.drawText(subtitle, 36f, 88f, subtitlePaint)
            }
        }

        paintHeader(canvas, true)
        var y = 118f

        fun newPageIfNeeded(neededHeight: Float) {
            if (y + neededHeight > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                paintHeader(canvas, false)
                y = 48f
            }
        }

        for ((sectionTitle, lines) in sections) {
            newPageIfNeeded(48f)
            canvas.drawText(sectionTitle, 36f, y, headerPaint)
            y += 18f
            for (line in lines) {
                val wrapped = wrapText(line, 86)
                for (wLine in wrapped) {
                    newPageIfNeeded(16f)
                    canvas.drawText(wLine, 42f, y, bodyPaint)
                    y += 14f
                }
            }
            y += 12f
        }

        newPageIfNeeded(28f)
        canvas.drawText(
            "GoalBin AI · Analytical decision-support only. Not guaranteed returns.",
            36f,
            pageHeight - 24f,
            subtitlePaint
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun exportSlipImage(
        context: Context,
        slip: BettingSlip,
        language: AppLanguage,
        strings: AppStrings = stringsFor(language)
    ): File {
        val width = 1080
        val height = 420 + (slip.selections.size.coerceAtLeast(1) * 230)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        canvas.drawColor(Color.parseColor("#080E1A"))
        val topBar = Paint().apply { color = Color.parseColor("#10B981") }
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, topBar)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.DEFAULT_BOLD
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 26f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#121C30")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F304D")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
        }
        val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
        }

        canvas.drawText("GOALBIN AI · ${strings.dailyAiSlips}", 60f, 84f, brandPaint)
        canvas.drawText("${DynamicTextLocalizer.slipTier(slip.tier, strings)}", 60f, 152f, titlePaint)
        val badge = if (slip.isSimulation) strings.simulationBadge else strings.bookmakerReadyBadge
        canvas.drawText("$badge  •  ${slip.dateKey}", 60f, 196f, mutedPaint)

        var y = 240f
        if (slip.selections.isEmpty()) {
            val rect = RectF(56f, y, width - 56f, y + 180f)
            canvas.drawRoundRect(rect, 24f, 24f, cardPaint)
            canvas.drawRoundRect(rect, 24f, 24f, borderPaint)
            canvas.drawText(strings.noBetTitle, 92f, y + 102f, selPaint)
        } else {
            for (sel in slip.selections) {
                val rect = RectF(56f, y, width - 56f, y + 200f)
                canvas.drawRoundRect(rect, 24f, 24f, cardPaint)
                canvas.drawRoundRect(rect, 24f, 24f, borderPaint)
                val marketLoc = DynamicTextLocalizer.marketName(sel.marketKey, sel.marketName, strings)
                val selLoc = DynamicTextLocalizer.selectionLabel(sel.marketKey, sel.selectionKey, sel.selectionLabel, strings)
                canvas.drawText("${sel.homeTeam} vs ${sel.awayTeam}", 92f, y + 58f, selPaint)
                canvas.drawText("${sel.leagueName} • $marketLoc", 92f, y + 100f, mutedPaint)
                canvas.drawText(selLoc, 92f, y + 150f, valuePaint)
                val oddsStr = LocalizedFormatter.formatDecimal(sel.oddsUsed, language)
                val probStr = LocalizedFormatter.formatPercent(sel.estimatedProbability * 100.0, language)
                val rightText = "@ $oddsStr  ($probStr)"
                canvas.drawText(rightText, width - 92f - mutedPaint.measureText(rightText), y + 150f, mutedPaint)
                y += 224f
            }
        }

        val footY = height - 110f
        val oddsTotal = slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—"
        val probTotal = slip.combinedProbability?.let { LocalizedFormatter.formatPercent(it * 100.0, language) } ?: "—"
        canvas.drawText("${strings.combinedOdds}: $oddsTotal   •   ${strings.combinedProb}: $probTotal", 60f, footY, valuePaint)
        canvas.drawText(strings.responsibleNoticeTitle, 60f, height - 48f, mutedPaint)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "goalbin_${slip.tier.name.lowercase()}_${slip.dateKey}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bitmap.recycle()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val words = text.split(" ")
        val result = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.length + word.length + 1 > maxChars && current.isNotEmpty()) {
                result.add(current.toString())
                current = StringBuilder(word)
            } else {
                if (current.isNotEmpty()) current.append(" ")
                current.append(word)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }
}
