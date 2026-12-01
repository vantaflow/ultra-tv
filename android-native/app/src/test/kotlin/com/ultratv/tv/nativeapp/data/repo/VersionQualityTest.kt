package com.ultratv.tv.nativeapp.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionQualityTest {
    @Test fun lueDansLeNom() {
        assertEquals(VersionQuality.UHD4K, VersionQuality.of("Nocturne 4K", null))
        assertEquals(VersionQuality.UHD4K, VersionQuality.of("Nocturne UHD", null))
        assertEquals(VersionQuality.FHD, VersionQuality.of("Nocturne FHD", null))
        assertEquals(VersionQuality.FHD, VersionQuality.of("Nocturne Full HD", null))
        assertEquals(VersionQuality.HD, VersionQuality.of("Nocturne HD", null))
        assertEquals(VersionQuality.SD, VersionQuality.of("Nocturne SD", null))
        assertEquals(VersionQuality.UHD8K, VersionQuality.of("Nocturne 8K", null))
    }

    @Test fun categorieEnRepli_etInconnuSansMention() {
        assertEquals(VersionQuality.UHD4K, VersionQuality.of("Nocturne", "Films 4K"))
        assertEquals(VersionQuality.HD, VersionQuality.of("Nocturne HD", "Films 4K"))   // le nom prime
        assertEquals(VersionQuality.UNKNOWN, VersionQuality.of("Nocturne", "Films VF"))
        assertEquals(VersionQuality.UNKNOWN, VersionQuality.of("Nocturne", null))
        assertEquals(null, VersionQuality.UNKNOWN.label)
    }

    @Test fun motEntierSeulement() {
        assertEquals(VersionQuality.UNKNOWN, VersionQuality.of("Shield", null))        // « hd » dans un mot
        assertEquals(VersionQuality.UNKNOWN, VersionQuality.of("Ford 40K Club", null))
    }

    @Test fun ordreDesQualites() =
        assertTrue(VersionQuality.UHD8K.rank > VersionQuality.UHD4K.rank && VersionQuality.UHD4K.rank > VersionQuality.FHD.rank &&
            VersionQuality.FHD.rank > VersionQuality.HD.rank && VersionQuality.HD.rank > VersionQuality.SD.rank && VersionQuality.SD.rank > VersionQuality.UNKNOWN.rank)

    @Test fun scoreAfficheAvantQualite() {
        assertTrue(VersionQuality.score("http://p", "X") > VersionQuality.score(null, "X 4K"))
        assertTrue(VersionQuality.score("http://p", "X 4K") > VersionQuality.score("http://p", "X HD"))
    }

    /** Box (2026-11-27) : catégorie « AMAZON DOCU-SERIES ⁴ᴷ ³⁸⁴⁰ᴾ » lue « Qualité inconnue ». */
    @Test fun categorieEnLettresDecoratives_4K() {
        assertEquals(VersionQuality.UHD4K, VersionQuality.of("MELANIA the Series", "AMAZON DOCU-SERIES ⁴ᴷ ³⁸⁴⁰ᴾ"))
        assertEquals(VersionQuality.UHD4K, VersionQuality.inText("APPLE+ SERIES ⁴ᴷ ³⁸⁴⁰ᴾ Dolby ᵛᴵˢᴵᵒⁿ"))
    }
}
