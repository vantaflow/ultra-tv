package com.ultratv.tv.nativeapp.data.versions

import com.ultratv.tv.nativeapp.data.repo.TitleGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class BestCopiesTest {
    private data class C(val id: Long, val name: String, val year: Int?, val score: Int = 0, val pid: Long = 1) {
        val key = TitleGroup.keyOf(name, year, false)
    }

    private fun pick(l: List<C>) = BestCopies.pick(l, { true }, { it.pid }, { it.key }, { it.score }, { it.id }).map { it.id }

    @Test fun copieSansAnnee_rejointLaCopieDatee() {
        // Cas vu dans les rangées : « Learning You - 2026 [MULTI-SUB] » et « Learning You - » (sans année).
        val l = listOf(C(1, "Learning You - 2026 [MULTI-SUB]", null, score = 5), C(2, "Learning You -", null), C(3, "Gabriella -", null), C(4, "Gabriella - 2026 [MULTI-SUB]", null))
        assertEquals(listOf(1L, 3L), pick(l))
    }

    @Test fun homonymesDAnneesDifferentes_laCopieSansAnneeResteAPart() {
        val l = listOf(C(1, "Dune", 1984), C(2, "Dune", 2021), C(3, "Dune", null))
        assertEquals(listOf(1L, 2L, 3L), pick(l))
    }

    @Test fun sourcesDifferentes_jamaisFusionnees() {
        val l = listOf(C(1, "Gabriella", 2026, pid = 1), C(2, "Gabriella", null, pid = 2))
        assertEquals(listOf(1L, 2L), pick(l))
    }

    @Test fun ordreConserve_etMeilleureCopieGardee() {
        val l = listOf(C(1, "Salish's 12 Games of Christmas", null), C(2, "Autre", 2020), C(3, "Salish's 12 Games of Christmas (2025)", null, score = 9))
        assertEquals(listOf(2L, 3L), pick(l))
    }
}
