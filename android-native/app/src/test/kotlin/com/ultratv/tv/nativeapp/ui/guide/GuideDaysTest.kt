package com.ultratv.tv.nativeapp.ui.guide

import com.ultratv.tv.nativeapp.data.repo.GuideSpan
import com.ultratv.tv.nativeapp.data.xmltv.XmltvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #248, #341 : jours du guide selon l'archive des chaînes et l'étendue choisie. */
class GuideDaysTest {
    @Test fun premierJour_selonLArchive_etLEtendue() {
        assertEquals(-1, GuideDays.firstDay(0, GuideSpan.NORMAL))
        assertEquals(-1, GuideDays.firstDay(1, GuideSpan.NORMAL))
        assertEquals(-3, GuideDays.firstDay(3, GuideSpan.NORMAL))
        assertEquals(-7, GuideDays.firstDay(30, GuideSpan.NORMAL))
        assertEquals(-15, GuideDays.firstDay(30, GuideSpan.WEEK))
        assertEquals(-7..1, GuideDays.days(GuideDays.firstDay(14, GuideSpan.NORMAL), GuideSpan.NORMAL.aheadDays))
    }

    @Test fun touchesRetourAvance_bornees() {
        assertEquals(-2, GuideDays.step(-1, forward = false, firstDay = -5, lastDay = 1))
        assertEquals(-5, GuideDays.step(-5, forward = false, firstDay = -5, lastDay = 1))
        assertEquals(1, GuideDays.step(1, forward = true, firstDay = -5, lastDay = 1))
        assertEquals(2, GuideDays.step(1, forward = true, firstDay = -5, lastDay = 7))
    }

    @Test fun jourHorsBornes_retourAujourdhui() {
        assertEquals(-4, GuideDays.valid(-4, -7, 1))
        assertEquals(0, GuideDays.valid(-4, -1, 1))
        assertEquals(0, GuideDays.valid(5, -1, 1))
        assertEquals(5, GuideDays.valid(5, -1, 7))
    }

    /** Un jour proposé au-delà de demain a toujours sa soirée dans la fenêtre téléchargée. */
    @Test fun joursProposes_toujoursTelecharges() {
        val now = 1_700_000_000_000L
        for (s in listOf(GuideSpan.THREE, GuideSpan.WEEK))
            assertTrue(guideWindowStart(now, s.aheadDays) + GUIDE_WINDOW_MS <= XmltvParser.defaultWindow(now, s).last)
        assertEquals((now - 2 * 3_600_000L)..(now + 24 * 3_600_000L), XmltvParser.defaultWindow(now))
    }

    @Test fun etendueNormale_requeteInchangee() {
        assertEquals("", GuideSpan.NORMAL.xtreamQuery())
        assertEquals("&prev_days=15&next_days=8", GuideSpan.WEEK.xtreamQuery())
        assertEquals(GuideSpan.NORMAL, GuideSpan.parse("inconnu"))
    }
}
