package com.example.core.i18n

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean,
    val locale: Locale
) {
    ENGLISH("en", "English", "English", false, Locale.US),
    PERSIAN("fa", "فارسی", "Persian (Farsi)", true, Locale.forLanguageTag("fa-IR")),
    SORANI("ckb", "کوردیی سۆرانی", "Kurdish Sorani", true, Locale.forLanguageTag("ckb-IQ"));

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class OddsFormat { DECIMAL, FRACTIONAL, AMERICAN }

object LocalizedFormatter {
    @Volatile
    var alwaysEnglishDigits: Boolean = false

    @Volatile
    var activeTimeZoneId: String = "AUTO"

    fun resolveTimeZone(overrideId: String? = null): TimeZone {
        val target = overrideId ?: activeTimeZoneId
        return if (target.isBlank() || target.equals("AUTO", ignoreCase = true)) {
            TimeZone.getDefault()
        } else {
            TimeZone.getTimeZone(target)
        }
    }

    fun formatTimezoneDisplay(tzId: String, language: AppLanguage): String {
        val tz = resolveTimeZone(tzId)
        val offsetMillis = tz.getOffset(System.currentTimeMillis())
        val totalMinutes = offsetMillis / 60_000
        val sign = if (totalMinutes >= 0) "+" else "-"
        val hours = abs(totalMinutes) / 60
        val mins = abs(totalMinutes) % 60
        val offsetStr = String.format(Locale.US, "UTC%s%02d:%02d", sign, hours, mins)
        val label = if (tzId.equals("AUTO", ignoreCase = true)) tz.id else tzId
        return localizeDigits("$label ($offsetStr)", language)
    }

    fun formatPercent(value: Double, language: AppLanguage, decimals: Int = 1): String {
        val clamped = value.coerceIn(0.0, 100.0)
        val raw = String.format(Locale.US, "%.${decimals}f%%", clamped)
        return localizeDigits(raw, language)
    }

    fun formatDecimal(value: Double, language: AppLanguage, decimals: Int = 2): String {
        val raw = String.format(Locale.US, "%.${decimals}f", value)
        return localizeDigits(raw, language)
    }

    fun formatSignedPercent(value: Double, language: AppLanguage, decimals: Int = 1): String {
        val sign = if (value > 0) "+" else ""
        val raw = String.format(Locale.US, "$sign%.${decimals}f%%", value)
        return localizeDigits(raw, language)
    }

    fun formatOdds(decimalOdds: Double?, format: OddsFormat, language: AppLanguage): String {
        if (decimalOdds == null || decimalOdds <= 1.0 || decimalOdds.isNaN() || decimalOdds.isInfinite()) {
            return "—"
        }
        val raw = when (format) {
            OddsFormat.DECIMAL -> String.format(Locale.US, "%.2f", decimalOdds)
            OddsFormat.FRACTIONAL -> {
                val num = ((decimalOdds - 1.0) * 100.0).roundToInt()
                val den = 100
                val g = gcd(num, den).coerceAtLeast(1)
                "${num / g}/${den / g}"
            }
            OddsFormat.AMERICAN -> {
                if (decimalOdds >= 2.0) {
                    "+${((decimalOdds - 1.0) * 100.0).roundToInt()}"
                } else {
                    val v = (-100.0 / (decimalOdds - 1.0)).roundToInt()
                    "$v"
                }
            }
        }
        return localizeDigits(raw, language)
    }

    fun formatInt(value: Int, language: AppLanguage): String {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        return localizeDigits(nf.format(value), language)
    }

    fun formatCurrency(amount: Double, currencySymbol: String, language: AppLanguage): String {
        val sign = if (amount < 0) "-" else if (amount > 0) "+" else ""
        val formatted = String.format(Locale.US, "%s%s%.2f", sign, currencySymbol, abs(amount))
        return localizeDigits(formatted, language)
    }

    fun formatLocalTime(utcMillis: Long, language: AppLanguage): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = resolveTimeZone()
        return "\u2066${localizeDigits(fmt.format(Date(utcMillis)), language)}\u2069"
    }

    fun formatLocalDate(utcMillis: Long, language: AppLanguage): String {
        val fmt = SimpleDateFormat("EEE, dd MMM", Locale.US)
        fmt.timeZone = resolveTimeZone()
        return "\u2066${localizeDigits(fmt.format(Date(utcMillis)), language)}\u2069"
    }

    fun formatDateTime(utcMillis: Long, language: AppLanguage): String {
        val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale.US)
        fmt.timeZone = resolveTimeZone()
        return "\u2066${localizeDigits(fmt.format(Date(utcMillis)), language)}\u2069"
    }

    /**
     * Returns [startOfDayMillis, endOfDayMillis] covering 00:00:00.000 .. 23:59:59.999
     * for the current calendar day in the active timezone (device default when "AUTO").
     */
    fun todayBoundsMillis(
        nowMillis: Long = System.currentTimeMillis(),
        overrideTimeZoneId: String? = null
    ): Pair<Long, Long> {
        val tz = resolveTimeZone(overrideTimeZoneId)
        val cal = java.util.Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis - 1L
        return start to end
    }

    fun dayKey(
        utcMillis: Long = System.currentTimeMillis(),
        overrideTimeZoneId: String? = null
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = resolveTimeZone(overrideTimeZoneId)
        return fmt.format(Date(utcMillis))
    }

    fun localizeDigits(input: String, language: AppLanguage): String {
        if (alwaysEnglishDigits || language == AppLanguage.ENGLISH) return input
        val targetDigits = if (language == AppLanguage.PERSIAN) {
            charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        } else {
            // Kurdish Sorani uses Eastern Arabic-Indic digits
            charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        }
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(targetDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }
}
