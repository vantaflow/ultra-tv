package com.ultratv.tv.nativeapp.ui.player.engine

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * ANR réels (1.3.78 à 1.3.80) : `MediaPlayer.getLength` lu par la MediaSession, `getVideoTracksCount` par la séance, et
 * `LibVLC.loadLibraries` dans le constructeur du moteur, tous sur le fil principal. L'interface lit désormais un état en
 * cache tenu par les événements, et les bibliothèques sont chargées une fois sur un fil dédié.
 */
class VlcStateCacheTest {
    @Test fun positionEtDuree_viennentDesEvenements() {
        val c = VlcStateCache()
        assertEquals(0L, c.timeMs)
        assertEquals(-1L, c.lengthMs)
        c.onLength(0)                     // direct : durée inconnue
        assertEquals(-1L, c.lengthMs)
        c.onLength(5_400_000)
        c.onTime(12_000)
        assertEquals(5_400_000L, c.lengthMs)
        assertEquals(12_000L, c.timeMs)
        c.onTime(-1)                      // LibVLC renvoie -1 avant la lecture
        assertEquals(0L, c.timeMs)
    }

    @Test fun deplacement_laBarreVaToutDeSuiteALaCible() {
        val c = VlcStateCache()
        c.onTime(10_000)
        c.onSeek(60_000)
        assertEquals(60_000L, c.timeMs)
    }

    @Test fun nouveauMedia_rienDeLAncienNeReste() {
        val c = VlcStateCache()
        c.onTime(30_000); c.onLength(90_000); c.onPlaying(true)
        c.videoTracks = 1
        c.audio = VlcStateCache.Tracks(listOf(1 to "Français"), 1)
        c.onLoad()
        assertEquals(0L, c.timeMs)
        assertEquals(-1L, c.lengthMs)
        assertFalse(c.playing)
        assertEquals(0, c.videoTracks)
        assertTrue(c.audio.list.isEmpty())
    }

    @Test fun premiereImage_prouveUnePisteVideo() {
        val c = VlcStateCache()
        c.onVout(0)
        assertEquals(0, c.videoTracks)
        c.onVout(1)
        assertEquals(1, c.videoTracks)
        c.videoTracks = 2
        c.onVout(1)                       // ne réduit jamais un nombre déjà relu
        assertEquals(2, c.videoTracks)
    }

    @Test fun bibliotheques_chargeesUneSeuleFois_horsDuFilAppelant() = runBlocking {
        val runs = AtomicInteger()
        val threads = mutableListOf<String>()
        val loader = OneShotLoader(start = { r -> Thread(r, "load-test").start() }) {
            runs.incrementAndGet(); threads += Thread.currentThread().name
        }
        assertFalse(loader.ready)
        loader.await()
        loader.await()
        loader.preload()
        assertTrue(loader.ready)
        assertEquals(1, runs.get())
        assertEquals(listOf("load-test"), threads)
    }

    @Test fun echecDeChargement_neBloquePasLaSeance() = runBlocking {
        val loader = OneShotLoader(start = { r -> Thread(r).start() }) { throw UnsatisfiedLinkError("absent") }
        loader.await()                    // l'échec ressortira à la création du moteur, déjà gérée
        assertTrue(loader.ready)
    }
}
