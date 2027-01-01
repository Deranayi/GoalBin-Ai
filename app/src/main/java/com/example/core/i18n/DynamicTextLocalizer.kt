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
                "WINHALF" -> "برد در یکی از نیمه‌ها"
                "EARLY" -> "زمان گل اول"
                "2HR" -> "نتیجه نیمه دوم"
                "SBH" -> "گلزنی در هر دو نیمه"
                "BTTSBH" -> "گلزنی هر دو در هر دو نیمه"
                "HTFT" -> "نیمه اول / پایان بازی"
                "COMBO" -> "بازار ترکیبی"
                "WTN" -> "برد بدون گل خورده"
                "1HCS" -> "نتیجه دقیق نیمه اول"
                "2HCS" -> "نتیجه دقیق نیمه دوم"
                "HSH" -> "پُرگل‌ترین نیمه"
                "LTS" -> "آخرین تیم گلزن"
                "HCRN" -> "کرنرهای میزبان"
                "ACRN" -> "کرنرهای میهمان"
                "1HCRN" -> "کرنرهای نیمه اول"
                "2HCRN" -> "کرنرهای نیمه دوم"
                "CRNM" -> "بیشترین کرنر"
                "CRN_H" -> "هندیکپ کرنر"
                "CRN_R" -> "مسابقه تا کرنر"
                "CRNH" -> "پُرکرنرترین نیمه"
                "HCRD" -> "کارت‌های میزبان"
                "ACRD" -> "کارت‌های میهمان"
                "1HCRD" -> "کارت‌های نیمه اول"
                "RED" -> "کارت قرمز"
                "SH" -> "مجموع شوت‌ها"
                "SOT" -> "شوت در چارچوب"
                "HSOT" -> "شوت در چارچوب میزبان"
                "ASOT" -> "شوت در چارچوب میهمان"
                "SOTM" -> "بیشترین شوت در چارچوب"
                "FOUL" -> "مجموع خطاها"
                "OFF" -> "مجموع آفسایدها"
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
                "WINHALF" -> "بردنەوە لە یەکێک لە نیوەکان"
                "EARLY" -> "کاتی یەکەم گۆڵ"
                "2HR" -> "ئەنجامی نیوەی دووەم"
                "SBH" -> "گۆڵ لە هەردوو نیوە"
                "BTTSBH" -> "گۆڵی هەردوو لە هەردوو نیوە"
                "HTFT" -> "نیوەی یەکەم / کۆتایی یاری"
                "COMBO" -> "بازاڕی تێکەڵاو"
                "WTN" -> "بردنەوە بەبێ گۆڵخواردن"
                "1HCS" -> "ئەنجامی وردی نیوەی یەکەم"
                "2HCS" -> "ئەنجامی وردی نیوەی دووەم"
                "HSH" -> "پڕگۆڵترین نیوە"
                "LTS" -> "دوا تیمی گۆڵکەر"
                "HCRN" -> "کۆرنەرەکانی خانەخوێ"
                "ACRN" -> "کۆرنەرەکانی میوان"
                "1HCRN" -> "کۆرنەرەکانی نیوەی یەکەم"
                "2HCRN" -> "کۆرنەرەکانی نیوەی دووەم"
                "CRNM" -> "زۆرترین کۆرنەر"
                "CRN_H" -> "هەندیکەپی کۆرنەر"
                "CRN_R" -> "پێشبڕکێ بۆ کۆرنەر"
                "CRNH" -> "پڕکۆرنەرترین نیوە"
                "HCRD" -> "کارتەکانی خانەخوێ"
                "ACRD" -> "کارتەکانی میوان"
                "1HCRD" -> "کارتەکانی نیوەی یەکەم"
                "RED" -> "کارتی سوور"
                "SH" -> "کۆی شوتەکان"
                "SOT" -> "شوت لە چوارچێوە"
                "HSOT" -> "شوت لە چوارچێوەی خانەخوێ"
                "ASOT" -> "شوت لە چوارچێوەی میوان"
                "SOTM" -> "زۆرترین شوت لە چوارچێوە"
                "FOUL" -> "کۆی هەڵەکان"
                "OFF" -> "کۆی ئۆفسایدەکان"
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
                "LTS_H" -> return if (fa) "گل آخر: $homeLabel" else "دوا گۆڵ: $homeLabel"
                "LTS_A" -> return if (fa) "گل آخر: $awayLabel" else "دوا گۆڵ: $awayLabel"
                "O5.5" -> return if (fa) "بیشتر از 5.5 گل" else "سەرووی 5.5 گۆڵ"
                "U5.5" -> return if (fa) "کمتر از 5.5 گل" else "خوارووی 5.5 گۆڵ"
                "1H_U1.5" -> return if (fa) "نیمه اول زیر 1.5" else "نیوەی یەکەم خوار 1.5"
                "1H_U2.5" -> return if (fa) "نیمه اول زیر 2.5" else "نیوەی یەکەم خوار 2.5"
                "2H_U1.5" -> return if (fa) "نیمه دوم زیر 1.5" else "نیوەی دووەم خوار 1.5"
                "2H_1" -> return if (fa) "$homeLabel نیمه دوم" else "$homeLabel نیوەی دووەم"
                "2H_X" -> return if (fa) "مساوی نیمه دوم" else "یەکسان نیوەی دووەم"
                "2H_2" -> return if (fa) "$awayLabel نیمه دوم" else "$awayLabel نیوەی دووەم"
                "H_WIN_HALF" -> return if (fa) "$homeLabel برد یک نیمه" else "$homeLabel بردنی نیوەیەک"
                "A_WIN_HALF" -> return if (fa) "$awayLabel برد یک نیمه" else "$awayLabel بردنی نیوەیەک"
                "NO_GOAL_10" -> return if (fa) "بدون گل تا دقیقه ۱۰" else "بێ گۆڵ تا خولەکی ١٠"
                "NO_GOAL_15" -> return if (fa) "بدون گل تا دقیقه ۱۵" else "بێ گۆڵ تا خولەکی ١٥"
                "H_SBH" -> return if (fa) "گلزنی $homeLabel در هر دو نیمه" else "گۆڵی $homeLabel لە هەردوو نیوە"
                "A_SBH" -> return if (fa) "گلزنی $awayLabel در هر دو نیمه" else "گۆڵی $awayLabel لە هەردوو نیوە"
                "GBH_YES" -> return if (fa) "گل در هر دو نیمه" else "گۆڵ لە هەردوو نیوە"
                "BTTS_BH" -> return if (fa) "گلزنی هر دو در هر دو نیمه" else "گۆڵی هەردوو لە هەردوو نیوە"
                "WM_2" -> return if (fa) "برد با اختلاف ۲ گل" else "بردنەوە بە جیاوازی ٢ گۆڵ"
                "WM_3+" -> return if (fa) "برد با اختلاف ۳+ گل" else "بردنەوە بە جیاوازی ٣+ گۆڵ"
                "HTFT_1_1" -> return "$homeLabel / $homeLabel"
                "HTFT_X_1" -> return if (fa) "مساوی / $homeLabel" else "یەکسان / $homeLabel"
                "HTFT_X_X" -> return if (fa) "مساوی / مساوی" else "یەکسان / یەکسان"
                "HTFT_X_2" -> return if (fa) "مساوی / $awayLabel" else "یەکسان / $awayLabel"
                "HTFT_2_2" -> return "$awayLabel / $awayLabel"
                "BTTS_O2.5" -> return if (fa) "هر دو گلزن و بالای 2.5" else "هەردوولا گۆڵ و سەرووی 2.5"
                "BTTS_O3.5" -> return if (fa) "هر دو گلزن و بالای 3.5" else "هەردوولا گۆڵ و سەرووی 3.5"
                "WIN_O1.5_H" -> return if (fa) "$homeLabel و بالای 1.5" else "$homeLabel و سەرووی 1.5"
                "WIN_O1.5_A" -> return if (fa) "$awayLabel و بالای 1.5" else "$awayLabel و سەرووی 1.5"
                "WIN_BTTS_H" -> return if (fa) "$homeLabel و گلزنی هر دو" else "$homeLabel و گۆڵی هەردوولا"
                "WIN_BTTS_A" -> return if (fa) "$awayLabel و گلزنی هر دو" else "$awayLabel و گۆڵی هەردوولا"
                "WTN_H" -> return if (fa) "$homeLabel برد بدون گل خورده" else "$homeLabel بردنی بێ گۆڵخواردن"
                "WTN_A" -> return if (fa) "$awayLabel برد بدون گل خورده" else "$awayLabel بردنی بێ گۆڵخواردن"
                "HSH_1" -> return if (fa) "نیمه اول" else "نیوەی یەکەم"
                "HSH_2" -> return if (fa) "نیمه دوم" else "نیوەی دووەم"
                "HSH_TIE" -> return if (fa) "برابر" else "یەکسان"
                "MCH_1" -> return if (fa) "نیمه اول" else "نیوەی یەکەم"
                "MCH_2" -> return if (fa) "نیمه دوم" else "نیوەی دووەم"
                "CRN_MORE_H" -> return if (fa) "کرنر بیشتر: $homeLabel" else "کۆرنەری زیاتر: $homeLabel"
                "CRN_MORE_A" -> return if (fa) "کرنر بیشتر: $awayLabel" else "کۆرنەری زیاتر: $awayLabel"
                "CRN_HC_H_-1.5" -> return if (fa) "$homeLabel -1.5 کرنر" else "$homeLabel -1.5 کۆرنەر"
                "CRN_FIRST_3_H" -> return if (fa) "$homeLabel اولین تا ۳" else "$homeLabel یەکەم بۆ ٣"
                "CRN_FIRST_5_H" -> return if (fa) "$homeLabel اولین تا ۵" else "$homeLabel یەکەم بۆ ٥"
                "CRN_FIRST_7_H" -> return if (fa) "$homeLabel اولین تا ۷" else "$homeLabel یەکەم بۆ ٧"
                "NO_RED_CARD" -> return if (fa) "بدون کارت قرمز" else "بێ کارتی سوور"
                "RED_YES" -> return if (fa) "کارت قرمز: بله" else "کارتی سوور: بەڵێ"
                "SOT_MORE_H" -> return if (fa) "شوت در چارچوب بیشتر: $homeLabel" else "شوتی زیاتر لە چوارچێوە: $homeLabel"
                "SOT_MORE_A" -> return if (fa) "شوت در چارچوب بیشتر: $awayLabel" else "شوتی زیاتر لە چوارچێوە: $awayLabel"
            }
            if (selectionKey.startsWith("AH_H_") || selectionKey.startsWith("EH_H_")) {
                val line = selectionKey.substringAfter("_H_")
                return "$homeLabel $line"
            }
            if (selectionKey.startsWith("AH_A_") || selectionKey.startsWith("EH_A_")) {
                val line = selectionKey.substringAfter("_A_")
                return "$awayLabel $line"
            }
            if (selectionKey.startsWith("H_O")) {
                val line = selectionKey.removePrefix("H_O")
                return if (fa) "$homeLabel بالای $line گل" else "$homeLabel سەرووی $line گۆڵ"
            }
            if (selectionKey.startsWith("H_U")) {
                val line = selectionKey.removePrefix("H_U")
                return if (fa) "$homeLabel زیر $line گل" else "$homeLabel خوار $line گۆڵ"
            }
            if (selectionKey.startsWith("A_O")) {
                val line = selectionKey.removePrefix("A_O")
                return if (fa) "$awayLabel بالای $line گل" else "$awayLabel سەرووی $line گۆڵ"
            }
            if (selectionKey.startsWith("A_U")) {
                val line = selectionKey.removePrefix("A_U")
                return if (fa) "$awayLabel زیر $line گل" else "$awayLabel خوار $line گۆڵ"
            }
            if (selectionKey.startsWith("C_O")) {
                val line = selectionKey.removePrefix("C_O")
                return if (fa) "بالای $line کرنر" else "سەرووی $line کۆرنەر"
            }
            if (selectionKey.startsWith("C_U")) {
                val line = selectionKey.removePrefix("C_U")
                return if (fa) "زیر $line کرنر" else "خوار $line کۆرنەر"
            }
            if (selectionKey.startsWith("HC_O")) {
                val line = selectionKey.removePrefix("HC_O")
                return if (fa) "$homeLabel بالای $line کرنر" else "$homeLabel سەرووی $line کۆرنەر"
            }
            if (selectionKey.startsWith("HC_U")) {
                val line = selectionKey.removePrefix("HC_U")
                return if (fa) "$homeLabel زیر $line کرنر" else "$homeLabel خوار $line کۆرنەر"
            }
            if (selectionKey.startsWith("AC_O")) {
                val line = selectionKey.removePrefix("AC_O")
                return if (fa) "$awayLabel بالای $line کرنر" else "$awayLabel سەرووی $line کۆرنەر"
            }
            if (selectionKey.startsWith("AC_U")) {
                val line = selectionKey.removePrefix("AC_U")
                return if (fa) "$awayLabel زیر $line کرنر" else "$awayLabel خوار $line کۆرنەر"
            }
            if (selectionKey.startsWith("1HC_O")) {
                val line = selectionKey.removePrefix("1HC_O")
                return if (fa) "نیمه اول بالای $line کرنر" else "نیوەی یەکەم سەرووی $line کۆرنەر"
            }
            if (selectionKey.startsWith("1HC_U")) {
                val line = selectionKey.removePrefix("1HC_U")
                return if (fa) "نیمه اول زیر $line کرنر" else "نیوەی یەکەم خوار $line کۆرنەر"
            }
            if (selectionKey.startsWith("2HC_O")) {
                val line = selectionKey.removePrefix("2HC_O")
                return if (fa) "نیمه دوم بالای $line کرنر" else "نیوەی دووەم سەرووی $line کۆرنەر"
            }
            if (selectionKey.startsWith("2HC_U")) {
                val line = selectionKey.removePrefix("2HC_U")
                return if (fa) "نیمه دوم زیر $line کرنر" else "نیوەی دووەم خوار $line کۆرنەر"
            }
            if (selectionKey.startsWith("YC_U")) {
                val line = selectionKey.removePrefix("YC_U")
                return if (fa) "زیر $line کارت" else "خوار $line کارت"
            }
            if (selectionKey.startsWith("HYC_O")) {
                val line = selectionKey.removePrefix("HYC_O")
                return if (fa) "$homeLabel بالای $line کارت" else "$homeLabel سەرووی $line کارت"
            }
            if (selectionKey.startsWith("HYC_U")) {
                val line = selectionKey.removePrefix("HYC_U")
                return if (fa) "$homeLabel زیر $line کارت" else "$homeLabel خوار $line کارت"
            }
            if (selectionKey.startsWith("AYC_O")) {
                val line = selectionKey.removePrefix("AYC_O")
                return if (fa) "$awayLabel بالای $line کارت" else "$awayLabel سەرووی $line کارت"
            }
            if (selectionKey.startsWith("AYC_U")) {
                val line = selectionKey.removePrefix("AYC_U")
                return if (fa) "$awayLabel زیر $line کارت" else "$awayLabel خوار $line کارت"
            }
            if (selectionKey.startsWith("1HYC_O")) {
                val line = selectionKey.removePrefix("1HYC_O")
                return if (fa) "نیمه اول بالای $line کارت" else "نیوەی یەکەم سەرووی $line کارت"
            }
            if (selectionKey.startsWith("1HYC_U")) {
                val line = selectionKey.removePrefix("1HYC_U")
                return if (fa) "نیمه اول زیر $line کارت" else "نیوەی یەکەم خوار $line کارت"
            }
            if (selectionKey.startsWith("SH_O")) {
                val line = selectionKey.removePrefix("SH_O")
                return if (fa) "بالای $line شوت" else "سەرووی $line شوت"
            }
            if (selectionKey.startsWith("SH_U")) {
                val line = selectionKey.removePrefix("SH_U")
                return if (fa) "زیر $line شوت" else "خوار $line شوت"
            }
            if (selectionKey.startsWith("SOT_H_O")) {
                val line = selectionKey.removePrefix("SOT_H_O")
                return if (fa) "$homeLabel بالای $line شوت در چارچوب" else "$homeLabel سەرووی $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("SOT_H_U")) {
                val line = selectionKey.removePrefix("SOT_H_U")
                return if (fa) "$homeLabel زیر $line شوت در چارچوب" else "$homeLabel خوار $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("SOT_A_O")) {
                val line = selectionKey.removePrefix("SOT_A_O")
                return if (fa) "$awayLabel بالای $line شوت در چارچوب" else "$awayLabel سەرووی $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("SOT_A_U")) {
                val line = selectionKey.removePrefix("SOT_A_U")
                return if (fa) "$awayLabel زیر $line شوت در چارچوب" else "$awayLabel خوار $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("SOT_O")) {
                val line = selectionKey.removePrefix("SOT_O")
                return if (fa) "بالای $line شوت در چارچوب" else "سەرووی $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("SOT_U")) {
                val line = selectionKey.removePrefix("SOT_U")
                return if (fa) "زیر $line شوت در چارچوب" else "خوار $line شوت لە چوارچێوە"
            }
            if (selectionKey.startsWith("FOULS_O")) {
                val line = selectionKey.removePrefix("FOULS_O")
                return if (fa) "بالای $line خطا" else "سەرووی $line هەڵە"
            }
            if (selectionKey.startsWith("FOULS_U")) {
                val line = selectionKey.removePrefix("FOULS_U")
                return if (fa) "زیر $line خطا" else "خوار $line هەڵە"
            }
            if (selectionKey.startsWith("OFF_O")) {
                val line = selectionKey.removePrefix("OFF_O")
                return if (fa) "بالای $line آفساید" else "سەرووی $line ئۆفساید"
            }
            if (selectionKey.startsWith("OFF_U")) {
                val line = selectionKey.removePrefix("OFF_U")
                return if (fa) "زیر $line آفساید" else "خوار $line ئۆفساید"
            }
            if (selectionKey.startsWith("1H_CS_")) {
                val score = selectionKey.removePrefix("1H_CS_").replace("_", "-")
                return if (fa) "نیمه اول $score" else "نیوەی یەکەم $score"
            }
            if (selectionKey.startsWith("2H_CS_")) {
                val score = selectionKey.removePrefix("2H_CS_").replace("_", "-")
                return if (fa) "نیمه دوم $score" else "نیوەی دووەم $score"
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
