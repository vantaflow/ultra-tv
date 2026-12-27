package com.ultratv.tv.nativeapp.ui.guide

import com.ultratv.tv.nativeapp.data.repo.GuideSpan
import com.ultratv.tv.nativeapp.data.xmltv.XmltvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #248, #341 : jours du guide selon l'archive des chaînes et l'étendue choisie. */
class GuideDaysTest {
    private val now = 1_700_000_000_000L
    private val day = 24 * 3_600_000L

    @Test fun joursProposes_selonLArchive_lEtendue_etLeGuideRecu() {
        assertEquals("guide vide : hier et demain", -1..1, GuideDays.bounds(GuideExtent(), GuideSpan.WEEK, now))
        val full = GuideExtent(archiveDays = 30, firstEndMs = now - 40 * day, lastEndMs = now + 40 * day)
        assertEquals(-7..1, GuideDays.bounds(full, GuideSpan.NORMAL, now))
        assertEquals(-7..3, GuideDays.bounds(full, GuideSpan.THREE, now))
        assertEquals(-15..7, GuideDays.bounds(full, GuideSpan.WEEK, now))
        assertEquals("sans archive, seulement hier", -1..7, GuideDays.bounds(full.copy(archiveDays = 0), GuideSpan.WEEK, now))
    }

    /** Vu sur box : fournisseur qui n'envoie que quelques jours, onglets vides jusqu'au bout de la semaine. */
    @Test fun fournisseurPlusCourtQueDemande_pasDOngletVide() {
        val short = GuideExtent(archiveDays = 7, firstEndMs = guideWindowStart(now, -2), lastEndMs = guideWindowStart(now, 2) + 3_600_000L)
        assertEquals(-2..2, GuideDays.bounds(short, GuideSpan.WEEK, now))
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
        for (s in listOf(GuideSpan.THREE, GuideSpan.WEEK))
            assertTrue(guideWindowStart(now, s.aheadDays) + GUIDE_WINDOW_MS <= XmltvParser.defaultWindow(now, s).last)
        assertEquals((now - 2 * 3_600_000L)..(now + 24 * 3_600_000L), XmltvParser.defaultWindow(now))
    }

    @Test fun valeurInconnue_etendueNormale() = assertEquals(GuideSpan.NORMAL, GuideSpan.parse("inconnu"))
}
