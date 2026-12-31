package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.stringsFor
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicTextLocalizerTest {

    @Test
    fun marketAndSelection_localizeForPersianAndSorani() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val fa = stringsFor(AppLanguage.PERSIAN)
        val ckb = stringsFor(AppLanguage.SORANI)

        assertEquals("Total Goals", DynamicTextLocalizer.marketName("OU", "Total Goals", en))
        assertNotEquals("Total Goals", DynamicTextLocalizer.marketName("OU", "Total Goals", fa))
        assertNotEquals("Total Goals", DynamicTextLocalizer.marketName("OU", "Total Goals", ckb))

        val faSel = DynamicTextLocalizer.selectionLabel("1X2", "1", "ARS Win", fa, "ARS", "CHE")
        val ckbSel = DynamicTextLocalizer.selectionLabel("1X2", "1", "ARS Win", ckb, "ARS", "CHE")
        assertTrue(faSel.contains("ARS"))
        assertTrue(ckbSel.contains("ARS"))
        assertNotEquals("ARS Win", faSel)
        assertNotEquals("ARS Win", ckbSel)
    }

    @Test
    fun tiersAndSettlements_localizeAcrossAllLanguages() {
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            for (tier in SlipTier.entries) {
                assertTrue(DynamicTextLocalizer.slipTier(tier, s).isNotBlank())
            }
            for (st in SelectionSettlement.entries) {
                assertTrue(DynamicTextLocalizer.settlement(st, s).isNotBlank())
            }
        }
    }

    @Test
    fun coverageNotesAndEventTypes_translateCleanly() {
        val fa = stringsFor(AppLanguage.PERSIAN)
        val ckb = stringsFor(AppLanguage.SORANI)

        val note = "Official starting lineups not yet published."
        assertEquals(fa.coverageNoLineups, DynamicTextLocalizer.coverageNote(note, fa))
        assertEquals(ckb.coverageNoLineups, DynamicTextLocalizer.coverageNote(note, ckb))

        assertEquals(fa.eventGoal, DynamicTextLocalizer.eventType("Goal", fa))
        assertEquals(fa.eventYellowCard, DynamicTextLocalizer.eventType("Yellow Card", fa))
        assertEquals(ckb.eventRedCard, DynamicTextLocalizer.eventType("Red Card", ckb))
        assertEquals(ckb.eventSubstitution, DynamicTextLocalizer.eventType("Substitution", ckb))
    }
}
