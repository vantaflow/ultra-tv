package com.ultratv.tv.nativeapp.data.quality

import com.ultratv.tv.nativeapp.data.repo.ChannelNameParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasuredQualityTest {
    @Test fun niveau_selonHauteurOuLargeur() {
        assertEquals(ChannelNameParser.Q_SD, MeasuredQuality.tier(720, 576))
        assertEquals(ChannelNameParser.Q_HD, MeasuredQuality.tier(1280, 720))
        assertEquals(ChannelNameParser.Q_FHD, MeasuredQuality.tier(1920, 1080))
        assertEquals(ChannelNameParser.Q_FHD, MeasuredQuality.tier(1920, 1088))
        // Format cinéma : 1920×800 reste du FHD.
        assertEquals(ChannelNameParser.Q_FHD, MeasuredQuality.tier(1920, 800))
        assertEquals(ChannelNameParser.Q_4K, MeasuredQuality.tier(3840, 2160))
        assertEquals(ChannelNameParser.Q_4K, MeasuredQuality.tier(3840, 2176))
        assertEquals(ChannelNameParser.Q_8K, MeasuredQuality.tier(7680, 4320))
        assertEquals(ChannelNameParser.Q_NONE, MeasuredQuality.tier(0, 0))
    }

    @Test fun niveau_depuisLibelle() {
        assertEquals(ChannelNameParser.Q_FHD, MeasuredQuality.tierOf("1920×1080"))
        assertEquals(ChannelNameParser.Q_HD, MeasuredQuality.tierOf("1280x720"))
        assertEquals(ChannelNameParser.Q_NONE, MeasuredQuality.tierOf(null))
        assertEquals(ChannelNameParser.Q_NONE, MeasuredQuality.tierOf("n/a"))
    }

    @Test fun cadence_arrondie() {
        assertEquals(24, MeasuredQuality.roundFps(23.976f))
        assertEquals(25, MeasuredQuality.roundFps(25f))
        assertEquals(30, MeasuredQuality.roundFps(29.97f))
        assertEquals(50, MeasuredQuality.roundFps(50f))
        assertEquals(60, MeasuredQuality.roundFps(59.94f))
        assertNull(MeasuredQuality.roundFps(null))
        assertNull(MeasuredQuality.roundFps(-1f))
        assertNull(MeasuredQuality.roundFps(Float.NaN))
        assertNull(MeasuredQuality.roundFps(1000f))
    }

    @Test fun mesure_gagneSurLeNom() {
        val m = MeasuredQuality.measure("1280×720", 50f)
        // Nom « 4K » mais flux réellement en 720p.
        assertEquals(ChannelNameParser.Q_HD, MeasuredQuality.effectiveTier(ChannelNameParser.Q_4K, m))
        // Aucune mesure : la pastille du nom reste.
        assertEquals(ChannelNameParser.Q_4K, MeasuredQuality.effectiveTier(ChannelNameParser.Q_4K, null))
        assertNull(MeasuredQuality.measure(null, 50f))
    }

    @Test fun libelleDuLecteur() {
        assertEquals("FHD · 50 fps", MeasuredQuality.osdLabel(ChannelNameParser.Q_4K, MeasuredQuality.measure("1920×1080", 50f)))
        assertEquals("HD", MeasuredQuality.osdLabel(ChannelNameParser.Q_FHD, MeasuredQuality.measure("1280×720", null)))
        assertEquals("4K", MeasuredQuality.osdLabel(ChannelNameParser.Q_4K, null))
        assertEquals("8K", MeasuredQuality.label(ChannelNameParser.Q_8K))
        assertNull(MeasuredQuality.osdLabel(ChannelNameParser.Q_NONE, null))
    }

    @Test fun stockage_encodeDecode() {
        val m = linkedMapOf("3:1234" to 3050, "3:abc:9" to 2000)
        assertEquals(m.toList(), MeasuredQualityStore.decode(MeasuredQualityStore.encode(m)))
        assertEquals(emptyList<Pair<String, Int>>(), MeasuredQualityStore.decode(null))
        assertEquals(listOf("a" to 1), MeasuredQualityStore.decode("a=1;bad;=2;b=x"))
    }
}
