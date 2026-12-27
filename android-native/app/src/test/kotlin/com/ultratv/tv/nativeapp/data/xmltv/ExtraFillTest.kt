package com.ultratv.tv.nativeapp.data.xmltv

import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.repo.GuideSpan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guide complémentaire : chaînes vides, et suite des chaînes trop courtes quand l'utilisateur demande plus de jours (#341). */
class ExtraFillTest {
    private val now = 1_700_000_000_000L
    private val h = 3_600_000L
    private val ends = mapOf(1L to now + 24 * h, 2L to now + 9 * 24 * h)
    private fun prog(ch: Long, start: Long) = EpgEntity(channelId = ch, title = "p", description = null, startMs = start, endMs = start + h)

    @Test fun etendueNormale_seulementLesChainesVides() {
        val f = ExtraFill(ends, GuideSpan.NORMAL, now)
        assertFalse(f.wants(1)); assertFalse(f.wants(2)); assertTrue(f.wants(3))
    }

    @Test fun septJours_prolongeLesChainesTropCourtes() {
        val f = ExtraFill(ends, GuideSpan.WEEK, now)
        assertTrue(f.wants(1)); assertFalse("déjà couverte", f.wants(2)); assertTrue(f.wants(3))
    }

    @Test fun programmesDeLaSource_jamaisRecouverts() {
        val f = ExtraFill(ends, GuideSpan.WEEK, now)
        assertFalse(f.keep(prog(1, now + 23 * h)))
        assertTrue("la suite", f.keep(prog(1, now + 24 * h)))
        assertTrue("chaîne vide", f.keep(prog(3, now)))
    }
}
