package com.example.core.i18n

import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipTier

object DynamicTextLocalizer {

    fun marketName(marketKey: String, fallback: String, s: AppStrings): String {
        if (s.language == AppLanguage.ENGLISH) return fallback
        return when (s.language) {
            AppLanguage.PERSIAN -> when (marketKey) {
                "1X2" -> "نتیجه بازی (1X2)"
                "DC" -> "شانس دوگانه"
                "DNB" -> "مساوی برگشت وجه (DNB)"
                "AH" -> "هندیکپ آسیایی"
                "EH" -> "هندیکپ اروپایی"
                "OU" -> "مجموع گل‌ها"
                "TGH" -> "گل‌های میزبان"
                "TGA" -> "گل‌های میهمان"
                "1HG" -> "گل‌های نیمه اول"
                "2HG" -> "گل‌های نیمه دوم"
                "BAND" -> "بازه تعداد گل‌ها"
                "BTTS" -> "گلزنی هر دو تیم"
                "BTTS1H" -> "گلزنی هر دو در نیمه اول"
                "BTTS2H" -> "گلزنی هر دو در نیمه دوم"
                "CRN" -> "مجموع کرنرها"
                "CRD" -> "مجموع کارت زرد"
                "1HR" -> "نتیجه نیمه اول"
                "WM" -> "تفاضل برد"
                "NG" -> "بدون گل (۰-۰)"
                "FTS" -> "اولین تیم گلزن"
                "CS" -> "نتیجه دقیق"
                else -> fallback
            }
            AppLanguage.SORANI -> when (marketKey) {
                "1X2" -> "ئەنجامی یاری (1X2)"
                "DC" -> "شانسی دووانە"
                "DNB" -> "یەکسانبوون پارە دەگەڕێنێتەوە (DNB)"
                "AH" -> "هەندیکەپی ئاسیایی"
                "EH" -> "هەندیکەپی ئەورووپی"
                "OU" -> "کۆی گۆڵەکان"
                "TGH" -> "گۆڵەکانی خانەخوێ"
                "TGA" -> "گۆڵەکانی میوان"
                "1HG" -> "گۆڵەکانی نیوەی یەکەم"
                "2HG" -> "گۆڵەکانی نیوەی دووەم"
                "BAND" -> "مەودای گۆڵەکان"
                "BTTS" -> "گۆڵی هەردوو تیم"
                "BTTS1H" -> "گۆڵی هەردوو لە نیوەی یەکەم"
                "BTTS2H" -> "گۆڵی هەردوو لە نیوەی دووەم"
                "CRN" -> "کۆی کۆرنەرەکان"
                "CRD" -> "کۆی کارتی زەرد"
                "1HR" -> "ئەنجامی نیوەی یەکەم"
                "WM" -> "جیاوازی بردنەوە"
                "NG" -> "بێ گۆڵ (٠-٠)"
                "FTS" -> "یەکەم تیمی گۆڵکەر"
                "CS" -> "ئەنجامی ورد"
                else -> fallback
            }
            AppLanguage.ENGLISH -> fallback
        }
    }

    fun selectionLabel(
        marketKey: String,
        selectionKey: String,
        fallback: String,
        s: AppStrings,
        homeShort: String? = null,
        awayShort: String? = null
    ): String {
        if (s.language == AppLanguage.ENGLISH) return fallback
        val fa = s.language == AppLanguage.PERSIAN
        val homeLabel = homeShort ?: fallback.removeSuffix(" Win").removeSuffix(" DNB").removeSuffix(" 1H").removeSuffix(" First")
        val awayLabel = awayShort ?: fallback.removeSuffix(" Win").removeSuffix(" DNB").removeSuffix(" 1H").removeSuffix(" First")

        if (selectionKey.isNotBlank()) {
            when (selectionKey) {
                "1" -> return if (fa) "برد $homeLabel" else "بردنەوەی $homeLabel"
                "X" -> return if (fa) "مساوی" else "یەکسانبوون"
                "2" -> return if (fa) "برد $awayLabel" else "بردنەوەی $awayLabel"
                "1X" -> return if (fa) "1X (میزبان یا مساوی)" else "1X (خانەخوێ یان یەکسان)"
                "X2" -> return if (fa) "X2 (مساوی یا میهمان)" else "X2 (یەکسان یان میوان)"
                "12" -> return if (fa) "12 (بدون مساوی)" else "12 (بێ یەکسانبوون)"
                "DNB_1" -> return if (fa) "$homeLabel (برگشت در مساوی)" else "$homeLabel (گەڕاندنەوە لە یەکسان)"
                "DNB_2" -> return if (fa) "$awayLabel (برگشت در مساوی)" else "$awayLabel (گەڕاندنەوە لە یەکسان)"
                "AH_H_-1.5" -> return "$homeLabel -1.5"
                "AH_A_-1.5" -> return "$awayLabel -1.5"
                "EH_H_+1" -> return "$homeLabel +1"
                "O0.5" -> return if (fa) "بیشتر از 0.5 گل" else "سەرووی 0.5 گۆڵ"
                "U0.5" -> return if (fa) "کمتر از 0.5 گل" else "خوارووی 0.5 گۆڵ"
                "O1.5" -> return if (fa) "بیشتر از 1.5 گل" else "سەرووی 1.5 گۆڵ"
                "U1.5" -> return if (fa) "کمتر از 1.5 گل" else "خوارووی 1.5 گۆڵ"
                "O2.5" -> return if (fa) "بیشتر از 2.5 گل" else "سەرووی 2.5 گۆڵ"
                "U2.5" -> return if (fa) "کمتر از 2.5 گل" else "خوارووی 2.5 گۆڵ"
                "O3.5" -> return if (fa) "بیشتر از 3.5 گل" else "سەرووی 3.5 گۆڵ"
                "U3.5" -> return if (fa) "کمتر از 3.5 گل" else "خوارووی 3.5 گۆڵ"
                "O4.5" -> return if (fa) "بیشتر از 4.5 گل" else "سەرووی 4.5 گۆڵ"
                "U4.5" -> return if (fa) "کمتر از 4.5 گل" else "خوارووی 4.5 گۆڵ"
                "1H_O0.5" -> return if (fa) "نیمه اول بالای 0.5" else "نیوەی یەکەم سەرووی 0.5"
                "1H_O1.5" -> return if (fa) "نیمه اول بالای 1.5" else "نیوەی یەکەم سەرووی 1.5"
                "2H_O0.5" -> return if (fa) "نیمه دوم بالای 0.5" else "نیوەی دووەم سەرووی 0.5"
                "2H_O1.5" -> return if (fa) "نیمه دوم بالای 1.5" else "نیوەی دووەم سەرووی 1.5"
                "0-1" -> return if (fa) "۰–۱ گل" else "٠–١ گۆڵ"
                "2-3" -> return if (fa) "۲–۳ گل" else "٢–٣ گۆڵ"
                "4+" -> return if (fa) "۴+ گل" else "٤+ گۆڵ"
                "YES" -> return if (fa) "هر دو گل بزنند: بله" else "گۆڵی هەردوولا: بەڵێ"
                "NO" -> return if (fa) "هر دو گل بزنند: خیر" else "گۆڵی هەردوولا: نەخێر"
                "1H_YES" -> return if (fa) "گلزنی هر دو در نیمه اول" else "گۆڵی هەردوولا نیوەی یەکەم"
                "2H_YES" -> return if (fa) "گلزنی هر دو در نیمه دوم" else "گۆڵی هەردوولا نیوەی دووەم"
                "C_O8.5" -> return if (fa) "بالای 8.5 کرنر" else "سەرووی 8.5 کۆرنەر"
                "C_O9.5" -> return if (fa) "بالای 9.5 کرنر" else "سەرووی 9.5 کۆرنەر"
                "C_O10.5" -> return if (fa) "بالای 10.5 کرنر" else "سەرووی 10.5 کۆرنەر"
                "C_U10.5" -> return if (fa) "زیر 10.5 کرنر" else "خوارووی 10.5 کۆرنەر"
                "YC_O2.5" -> return if (fa) "بالای 2.5 کارت" else "سەرووی 2.5 کارت"
                "YC_O3.5" -> return if (fa) "بالای 3.5 کارت" else "سەرووی 3.5 کارت"
                "YC_O4.5" -> return if (fa) "بالای 4.5 کارت" else "سەرووی 4.5 کارت"
                "1H_1" -> return if (fa) "$homeLabel نیمه اول" else "$homeLabel نیوەی یەکەم"
                "1H_X" -> return if (fa) "مساوی نیمه اول" else "یەکسان نیوەی یەکەم"
                "1H_2" -> return if (fa) "$awayLabel نیمه اول" else "$awayLabel نیوەی یەکەم"
                "WM_1" -> return if (fa) "برد با اختلاف ۱ گل" else "بردنەوە بە جیاوازی ١ گۆڵ"
                "WM_2+" -> return if (fa) "برد با اختلاف ۲+ گل" else "بردنەوە بە جیاوازی ٢+ گۆڵ"
                "NG_YES" -> return if (fa) "بدون گل" else "بێ گۆڵ"
                "FTS_H" -> return if (fa) "گل اول: $homeLabel" else "یەکەم گۆڵ: $homeLabel"
                "FTS_A" -> return if (fa) "گل اول: $awayLabel" else "یەکەم گۆڵ: $awayLabel"
            }
            if (selectionKey.startsWith("H_O")) {
                val line = selectionKey.removePrefix("H_O")
                return if (fa) "$homeLabel بالای $line گل" else "$homeLabel سەرووی $line گۆڵ"
            }
            if (selectionKey.startsWith("A_O")) {
                val line = selectionKey.removePrefix("A_O")
                return if (fa) "$awayLabel بالای $line گل" else "$awayLabel سەرووی $line گۆڵ"
            }
            if (selectionKey.startsWith("CS_")) {
                val score = selectionKey.removePrefix("CS_").replace("_", "-")
                return if (fa) "$score (برآورد برتر مدل)" else "$score (باشترین خەمڵاندن)"
            }
        }

        // Fallback matching when prediction/slip record doesn't carry a selectionKey
        return when {
            fallback.startsWith("Over ") -> fallback.replace("Over ", if (fa) "بیشتر از " else "سەرووی ")
                .replace(" Corners", if (fa) " کرنر" else " کۆرنەر")
                .replace(" Cards", if (fa) " کارت" else " کارت")
            fallback.startsWith("Under ") -> fallback.replace("Under ", if (fa) "کمتر از " else "خوارووی ")
                .replace(" Corners", if (fa) " کرنر" else " کۆرنەر")
            fallback == "Draw" -> if (fa) "مساوی" else "یەکسانبوون"
            fallback == "BTTS Yes" -> if (fa) "گلزنی هر دو: بله" else "گۆڵی هەردوولا: بەڵێ"
            fallback == "BTTS No" -> if (fa) "گلزنی هر دو: خیر" else "گۆڵی هەردوولا: نەخێر"
            fallback.endsWith(" Win") -> if (fa) "برد ${fallback.removeSuffix(" Win")}" else "بردنەوەی ${fallback.removeSuffix(" Win")}"
            else -> fallback
        }
    }

    fun slipTier(tier: SlipTier, s: AppStrings): String = when (tier) {
        SlipTier.SAFE -> s.slipSafe
        SlipTier.NORMAL -> s.slipNormal
        SlipTier.RISKY -> s.slipRisky
    }

    fun settlement(status: SelectionSettlement, s: AppStrings): String = when (status) {
        SelectionSettlement.PENDING -> s.statusPending
        SelectionSettlement.WON -> s.statusWon
        SelectionSettlement.LOST -> s.statusLost
        SelectionSettlement.VOID -> s.statusVoid
        SelectionSettlement.HALF_WON -> s.statusHalfWon
        SelectionSettlement.HALF_LOST -> s.statusHalfLost
    }

    fun eventType(rawType: String, s: AppStrings): String {
        val lower = rawType.lowercase()
        return when {
            "yellow" in lower -> s.eventYellowCard
            "red" in lower -> s.eventRedCard
            "sub" in lower -> s.eventSubstitution
            "goal" in lower || "penalty" in lower -> s.eventGoal
            else -> rawType
        }
    }

    fun coverageNote(rawNote: String, s: AppStrings): String = when {
        rawNote.startsWith("Bookmaker odds unavailable") -> s.coverageNoBookOdds
        rawNote.startsWith("Pre-match detailed xG") -> s.coverageNoStats
        rawNote.startsWith("Official starting lineups") -> s.coverageNoLineups
        rawNote.startsWith("No confirmed injury") -> s.coverageNoInjuries
        else -> rawNote
    }

    fun rejectedReason(rawReason: String, s: AppStrings): String {
        if (s.language == AppLanguage.ENGLISH) return rawReason
        val fa = s.language == AppLanguage.PERSIAN
        return when {
            rawReason.startsWith("Insufficient data confidence") ->
                if (fa) rawReason.replace("Insufficient data confidence", "اطمینان داده ناکافی")
                else rawReason.replace("Insufficient data confidence", "متمانەی داتا بەس نییە")
            rawReason.startsWith("Negative EV") ->
                if (fa) rawReason.replace("Negative EV", "ارزش مورد انتظار منفی")
                else rawReason.replace("Negative EV", "بەهای چاوەڕوانکراوی نێگەتیڤ")
            rawReason.startsWith("High variance / low probability") ->
                if (fa) rawReason.replace("High variance / low probability", "نوسان بالا / احتمال کم")
                else rawReason.replace("High variance / low probability", "ناجێگیری بەرز / ئەگەری کەم")
            rawReason.startsWith("Edge below minimum reliability") ->
                if (fa) "برتری آماری کمتر از حداقل آستانه اعتبار"
                else "باڵادەستی ئاماری کەمترە لە کەمترین ئاستی متمانە"
            else -> rawReason
        }
    }

    fun slipRationale(tier: SlipTier, probability: Double, dataConfidence: Int, oddsUsed: Double, s: AppStrings): String {
        val pct = LocalizedFormatter.formatPercent(probability * 100.0, s.language)
        val conf = LocalizedFormatter.formatInt(dataConfidence, s.language)
        val odds = LocalizedFormatter.formatDecimal(oddsUsed, s.language)
        return when (s.language) {
            AppLanguage.ENGLISH -> when (tier) {
                SlipTier.SAFE -> "High modeled stability ($pct) with $conf/100 data confidence."
                SlipTier.NORMAL -> "Balanced probability ($pct) and strong quantitative profile."
                SlipTier.RISKY -> "Aggressive return profile @ $odds — elevated variance, treat as high-risk simulation."
            }
            AppLanguage.PERSIAN -> when (tier) {
                SlipTier.SAFE -> "پایداری بالای مدل ($pct) همراه با اطمینان داده $conf/۱۰۰."
                SlipTier.NORMAL -> "احتمال متعادل ($pct) و شاخص کمی ارزشمند."
                SlipTier.RISKY -> "پروفایل بازدهی تهاجمی با ضریب $odds — نوسان بالا، صرفاً شبیه‌سازی پرریسک."
            }
            AppLanguage.SORANI -> when (tier) {
                SlipTier.SAFE -> "سەقامگیری بەرزی مۆدێل ($pct) لەگەڵ متمانەی داتای $conf/١٠٠."
                SlipTier.NORMAL -> "ئەگەری هاوسەنگ ($pct) و پڕۆفایلی ئاماری بەهادار."
                SlipTier.RISKY -> "قازانجی چاوەڕوانکراوی بەرز بە ڕێژەی $odds — مەترسی و ناجێگیری زۆرە."
            }
        }
    }

    fun noBetReason(rawReason: String?, s: AppStrings): String = when {
        s.language == AppLanguage.ENGLISH -> rawReason ?: s.noBetMessage
        else -> s.noBetReasonShort
    }

    fun correlationWarning(rawWarning: String, s: AppStrings): String =
        if (s.language == AppLanguage.ENGLISH) rawWarning else s.correlationGenericWarning
}
