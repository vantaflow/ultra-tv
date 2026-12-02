package com.ultratv.tv.nativeapp.data.timeshift

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DvrMathTest {
    private val w = DvrWindow(durationMs = 600_000, positionMs = 600_000)   // fenêtre de 10 min, au direct

    @Test fun fenetreUtilisable_auDelaDUneMinute() {
        assertFalse(DvrMath.usable(null))
        assertFalse(DvrMath.usable(DvrWindow(30_000, 30_000)))
        assertTrue(DvrMath.usable(DvrWindow(60_000, 60_000)))
        assertTrue(DvrMath.usable(w))
    }

    @Test fun sauts_bornesALaFenetre() {
        assertEquals(570_000L, DvrMath.jump(w, -30))
        // Jamais au-delà du direct.
        assertEquals(600_000L, DvrMath.jump(w, 30))
        // Jamais collé au début : la fenêtre glisse pendant la pause.
        assertEquals(DvrMath.START_MARGIN_MS, DvrMath.jump(w.copy(positionMs = 20_000), -60))
    }

    @Test fun retardEtLargeur() {
        assertEquals(0, DvrMath.behindLiveSec(w))
        assertEquals(155, DvrMath.behindLiveSec(w.copy(positionMs = 445_000)))
        assertEquals(600, DvrMath.windowSec(w))
        assertEquals(0, DvrMath.behindLiveSec(w.copy(positionMs = 700_000)))
    }

    @Test fun procheDuDebut() {
        assertTrue(DvrMath.nearStart(w.copy(positionMs = 1_000)))
        assertFalse(DvrMath.nearStart(w.copy(positionMs = 10_000)))
    }
}
