package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceLocalPrefsTest {
    private fun p(id: Long) = ProviderEntity(id = id, name = "S$id", kind = "XTREAM", baseUrl = "http://h", username = "u", password = "p")

    @Test fun sourcesDesactivees_retireesDesSourcesUtilisables() {
        val all = listOf(p(1), p(2), p(3))
        assertEquals(listOf(1L, 3L), SourceLocalRules.enabled(all, setOf(2L)).map { it.id })
        assertEquals(all, SourceLocalRules.enabled(all, emptySet()))
    }

    @Test fun derniereSourceActive_nePeutPasEtreDesactivee() {
        val all = listOf(p(1), p(2))
        assertTrue(SourceLocalRules.canDisable(all, emptySet(), 1))
        assertFalse(SourceLocalRules.canDisable(all, setOf(2L), 1))
        assertFalse(SourceLocalRules.canDisable(listOf(p(1)), emptySet(), 1))
        // Déjà désactivée : rien à faire.
        assertFalse(SourceLocalRules.canDisable(all, setOf(1L), 1))
    }

    @Test fun alerteMasquee_seulementPourLaMemeErreur() {
        val m = mapOf(5L to "AUTH")
        assertTrue(SourceLocalRules.isMuted(m, 5, "AUTH"))
        assertFalse(SourceLocalRules.isMuted(m, 5, "NETWORK"))
        assertFalse(SourceLocalRules.isMuted(m, 6, "AUTH"))
    }

    @Test fun encodage_allerRetour() {
        assertEquals(setOf(3L, 12L), SourceLocalRules.decodeIds(SourceLocalRules.encodeIds(setOf(12L, 3L))))
        assertEquals(emptySet<Long>(), SourceLocalRules.decodeIds(null))
        val m = mapOf(1L to "AUTH", 7L to "TIMEOUT")
        assertEquals(m, SourceLocalRules.decodeMutes(SourceLocalRules.encodeMutes(m)))
        assertEquals(emptyMap<Long, String>(), SourceLocalRules.decodeMutes("x=,=AUTH,abc"))
    }

    @Test fun stockage_persisteEtOublieUneSourceSupprimee() {
        val store = HashMap<String, String>()
        val a = SourceLocalPrefs({ store[it] }, { k, v -> if (v == null) store.remove(k) else store[k] = v })
        a.setDisabled(2, true)
        a.mute(4, "AUTH")
        // Relu par une nouvelle instance (redémarrage de l'appli).
        val b = SourceLocalPrefs({ store[it] }, { k, v -> if (v == null) store.remove(k) else store[k] = v })
        assertTrue(b.isDisabled(2))
        assertEquals(mapOf(4L to "AUTH"), b.mutes.value)
        b.unmute(4)
        assertTrue(b.mutes.value.isEmpty())
        b.forget(2)
        assertFalse(b.isDisabled(2))
        assertTrue(store.isEmpty())
    }
}
