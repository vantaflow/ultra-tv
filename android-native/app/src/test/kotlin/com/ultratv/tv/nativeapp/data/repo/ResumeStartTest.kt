package com.ultratv.tv.nativeapp.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

/** #342 : un épisode vu en entier repart du début, au lieu de reprendre à sa fin et de passer aussitôt au suivant. */
class ResumeStartTest {
    @Test fun titreTermineRepartDuDebut() {
        assertEquals(0L, resumeStartMs(1_500_000, 1_500_000))
        assertEquals(0L, resumeStartMs(1_440_000, 1_500_000))
    }

    @Test fun titreCommenceReprendALaPosition() {
        assertEquals(1_439_999L, resumeStartMs(1_439_999, 1_500_000))
        assertEquals(120_000L, resumeStartMs(120_000, 1_500_000))
    }

    @Test fun dureeInconnueGardeLaPosition() {
        assertEquals(120_000L, resumeStartMs(120_000, 0))
    }
}
