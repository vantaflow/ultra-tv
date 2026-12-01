package com.ultratv.tv.nativeapp.data.versions

import com.ultratv.tv.nativeapp.data.repo.VersionQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Présélection, puces visibles, audio 5.1 : la logique pure du choix de version. */
class VersionLogicTest {
    private fun v(id: Long, q: VersionQuality = VersionQuality.UNKNOWN, poster: Boolean = true, progress: Long = 0, at: Long = 0, duration: Long = 0) =
        VersionOption(id, "r$id", "c$id", "Cat $id", "fr", q, null, poster, progress, duration, at)

    @Test fun choixRetenu_prioritaire() {
        val list = listOf(v(1, VersionQuality.UHD4K), v(2, VersionQuality.HD, progress = 5_000, at = 9), v(3))
        assertEquals("r3", VersionLogic.preselect(list, "r3")!!.remoteId)
    }

    @Test fun choixRetenuDisparu_estIgnore_puisProgression() {
        val list = listOf(v(1, VersionQuality.UHD4K), v(2, VersionQuality.HD, progress = 5_000, at = 9))
        assertEquals("r2", VersionLogic.preselect(list, "r99")!!.remoteId)
    }

    @Test fun plusieursCopiesCommencees_laPlusRecente() {
        val list = listOf(v(1, progress = 100, at = 5), v(2, progress = 100, at = 8), v(3))
        assertEquals("r2", VersionLogic.preselect(list, null)!!.remoteId)
    }

    @Test fun sansChoixNiProgression_representant_afficheQualiteId() {
        // Affiche d'abord, puis meilleure qualité, puis plus petit id.
        assertEquals("r2", VersionLogic.preselect(listOf(v(1, VersionQuality.UHD8K, poster = false), v(2, VersionQuality.HD), v(3, VersionQuality.HD)), null)!!.remoteId)
        assertEquals("r3", VersionLogic.preselect(listOf(v(2, VersionQuality.HD), v(3, VersionQuality.UHD4K)), null)!!.remoteId)
        assertEquals("r1", VersionLogic.preselect(listOf(v(1), v(2)), null)!!.remoteId)
        assertNull(VersionLogic.preselect(emptyList(), null))
    }

    @Test fun ordreDAffichage_meilleureQualiteDAbord() {
        val ids = VersionLogic.displayOrder(listOf(v(1, VersionQuality.HD), v(2, VersionQuality.UHD4K), v(3, VersionQuality.FHD), v(4, VersionQuality.UNKNOWN))).map { it.entityId }
        assertEquals(listOf(2L, 3L, 1L, 4L), ids)
    }

    @Test fun troisVersionsOuMoins_toutesEnPuces_sansToutes() {
        val three = listOf(v(1, VersionQuality.HD), v(2, VersionQuality.UHD4K), v(3, VersionQuality.FHD))
        assertEquals(3, VersionLogic.chips(three, "r1").size)
        assertFalse(VersionLogic.showAllChip(3))
        assertFalse(VersionLogic.showAllChip(2))
    }

    @Test fun plusDeTrois_troisPuces_etPuceToutes() {
        val five = (1L..5L).map { v(it, VersionQuality.entries[it.toInt()]) }   // 5 = 8K ... 1 = SD
        assertTrue(VersionLogic.showAllChip(5))
        val chips = VersionLogic.chips(five, "r5")
        assertEquals(3, chips.size)
        assertEquals(listOf("r5", "r4", "r3"), chips.map { it.remoteId })
    }

    /** Fiche série (colonne de gauche) : 3 emplacements, « Toutes (N) › » comprise. */
    @Test fun ficheSerie_troisEmplacements_puisPuceChoisieEtToutes() {
        val three = listOf(v(1, VersionQuality.HD), v(2, VersionQuality.UHD4K), v(3, VersionQuality.FHD))
        assertEquals(3, VersionLogic.chips(three, "r1", VersionLogic.SERIES_SLOTS).size)
        assertFalse(VersionLogic.showAllChip(3, VersionLogic.SERIES_SLOTS))
        val four = three + v(4, VersionQuality.SD)
        assertTrue(VersionLogic.showAllChip(4, VersionLogic.SERIES_SLOTS))
        assertEquals(listOf("r2", "r3"), VersionLogic.chips(four, "r2", VersionLogic.SERIES_SLOTS).map { it.remoteId })
        // La version choisie reste visible même hors des premières : elle prend la dernière place.
        assertEquals(listOf("r2", "r4"), VersionLogic.chips(four, "r4", VersionLogic.SERIES_SLOTS).map { it.remoteId })
    }

    @Test fun versionChoisieHorsDesTroisPremieres_resteVisible() {
        val five = (1L..5L).map { v(it, VersionQuality.entries[it.toInt()]) }
        val chips = VersionLogic.chips(five, "r1")        // la pire qualité, choisie
        assertEquals(3, chips.size)
        assertEquals(listOf("r5", "r4", "r1"), chips.map { it.remoteId })
    }

    @Test fun progressionEnPourcent_seulementSiDureeConnue() {
        assertEquals(40, v(1, progress = 40, duration = 100).seenPercent)
        assertNull(v(1, progress = 40, duration = 0).seenPercent)
        assertNull(v(1, progress = 0, duration = 100).seenPercent)
        assertEquals(99, v(1, progress = 100, duration = 100).seenPercent)
    }

    @Test fun audioAnnonce() {
        assertEquals("5.1", VersionLogic.audioIn("Film", "Français 5.1 · 4K"))
        assertEquals("7.1", VersionLogic.audioIn("Film 7.1 Atmos", null))
        assertNull(VersionLogic.audioIn("Film 15.1", "Cat 2.1"))
        assertNull(VersionLogic.audioIn(null, null))
    }
}
