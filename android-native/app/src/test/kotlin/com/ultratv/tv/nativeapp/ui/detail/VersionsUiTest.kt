package com.ultratv.tv.nativeapp.ui.detail

import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.repo.VersionQuality
import com.ultratv.tv.nativeapp.data.versions.VersionLogic
import com.ultratv.tv.nativeapp.data.versions.VersionOption
import com.ultratv.tv.nativeapp.data.versions.VersionSet
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.versionAllChip
import com.ultratv.tv.nativeapp.i18n.versionPanelCount
import com.ultratv.tv.nativeapp.i18n.versionSeen
import com.ultratv.tv.nativeapp.i18n.versionsTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Données affichées de la rangée « Version · N disponibles » et du panneau : rien d'inventé, libellés traduits, puces limitées aux emplacements. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VersionsUiTest {
    @Before fun setUp() { I18n.init(ApplicationProvider.getApplicationContext()) }

    private fun opt(id: Long, q: VersionQuality, lang: String = "fr", cat: String? = "Films 4K", progress: Long = 0, duration: Long = 0, runtime: Int? = null) =
        VersionOption(id, "r$id", "c$id", cat, lang, q, null, true, progress, duration, if (progress > 0) 5L else 0L, runtime)

    private fun set(vararg o: VersionOption, selected: Int = 0) = VersionSet("nocturne|2021", o.toList(), o[selected])

    private val fr get() = DesignStrings(AppLang.French)
    private val en get() = DesignStrings(AppLang.English)

    @Test fun uneSeuleCopie_aucuneRangee() {
        assertNull(buildVersionsUi(set(opt(1, VersionQuality.HD)), fr, "h", "min"))
        assertNull(buildVersionsUi(null, fr, "h", "min"))
    }

    @Test fun deuxCopies_puces_etPastilleDeQualiteDeLaVersionChoisie() {
        val ui = buildVersionsUi(set(opt(1, VersionQuality.HD), opt(2, VersionQuality.UHD4K), selected = 1), fr, "h", "min")!!
        assertEquals(2, ui.count)
        assertEquals(listOf("r2", "r1"), ui.chips.map { it.remoteId })      // meilleure qualité d'abord
        assertEquals("4K", ui.selected?.badge)
        assertEquals("4K", ui.selected?.quality)
        assertFalse(ui.showAllChip)
    }

    @Test fun qualiteInconnue_neSAfichePasCommeConnue() {
        val ui = buildVersionsUi(set(opt(1, VersionQuality.UNKNOWN), opt(2, VersionQuality.HD)), fr, "h", "min")!!
        val unknown = ui.all.first { it.remoteId == "r1" }
        assertEquals("Qualité inconnue", unknown.quality)
        assertNull(unknown.badge)
    }

    @Test fun detail_langueConnue_puisCategorie_courtQuandOnPeut() {
        val ui = buildVersionsUi(set(opt(1, VersionQuality.HD, lang = "fr", cat = "Films VF"), opt(2, VersionQuality.FHD, lang = "", cat = "Films")), fr, "h", "min")!!
        val a = ui.all.first { it.remoteId == "r1" }
        assertEquals("Français · Films VF", a.detail)
        assertEquals("Français", a.detailShort)
        assertEquals("Films", ui.all.first { it.remoteId == "r2" }.detail)       // langue inconnue : omise
        assertNull(ui.all.first { it.remoteId == "r2" }.detailShort)
    }

    @Test fun puceEtroite_prendLeDetailCourtSiIlTient() {
        val c = buildVersionsUi(set(opt(1, VersionQuality.HD, lang = "fr", cat = "Catégorie très longue du fournisseur"), opt(2, VersionQuality.FHD)), fr, "h", "min")!!.all.first { it.remoteId == "r1" }
        assertEquals(c.detail, chipDetail(c) { true })
        assertEquals("Français", chipDetail(c) { it == "Français" })
        assertEquals(c.detail, chipDetail(c) { false })          // rien ne tient : le complet, coupé par « … » à l'affichage
    }

    @Test fun progressionEtDuree_seulementSiConnues() {
        val ui = buildVersionsUi(set(opt(1, VersionQuality.HD, progress = 40, duration = 100), opt(2, VersionQuality.FHD, runtime = 118)), fr, "h", "min")!!
        assertEquals("Vu à 40 %", ui.all.first { it.remoteId == "r1" }.seen)
        assertNull(ui.all.first { it.remoteId == "r1" }.duration)                  // commencée : pas de durée
        assertEquals("1 h 58", ui.all.first { it.remoteId == "r2" }.duration)
        assertNull(ui.all.first { it.remoteId == "r2" }.seen)
    }

    @Test fun emplacements_filmQuatre_serieTrois_chipToutes() {
        val five = (1L..5L).map { opt(it, VersionQuality.entries[it.toInt()]) }
        val film = buildVersionsUi(set(*five.toTypedArray()), fr, "h", "min")!!
        assertEquals(3, film.chips.size); assertTrue(film.showAllChip); assertEquals(5, film.all.size)
        val serie = buildVersionsUi(set(*five.toTypedArray()), fr, "h", "min", VersionLogic.SERIES_SLOTS)!!
        assertEquals(2, serie.chips.size); assertTrue(serie.showAllChip)
    }

    @Test fun libellesTraduits_francaisEtAnglais_differents() {
        assertEquals("Version · 3 disponibles", fr.versionsTitle(3))
        assertEquals("Version · 3 available", en.versionsTitle(3))
        assertEquals("Toutes (5) ›", fr.versionAllChip(5))
        assertEquals("All (5) ›", en.versionAllChip(5))
        assertNotEquals(fr.versionPanelCount(2, true), fr.versionPanelCount(2, false))
        assertNotNull(en.versionSeen(40)); assertEquals("Watched 40%", en.versionSeen(40))
    }
}
