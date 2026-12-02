package com.ultratv.tv.nativeapp.data.repo

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommitGroupTest {
    private var now = 0L
    private val commits = mutableListOf<List<Int>>()
    private fun group(rows: Int = 5, ms: Long = 1_000) = CommitGroup<Int>(rows, ms, clock = { now }) { commits += it }

    @Test fun regroupeJusquAuSeuilDeLignes() = runBlocking {
        val g = group(rows = 5)
        g.add(listOf(1, 2)); g.add(listOf(3, 4))
        assertTrue(commits.isEmpty())
        g.add(listOf(5, 6))
        assertEquals(listOf(listOf(1, 2, 3, 4, 5, 6)), commits)
    }

    @Test fun ecritApresLeDelaiMemeSousLeSeuil() = runBlocking {
        val g = group(rows = 100, ms = 1_000)
        g.add(listOf(1))
        now = 999; g.add(listOf(2))
        assertTrue(commits.isEmpty())
        now = 1_000; g.add(listOf(3))
        assertEquals(listOf(listOf(1, 2, 3)), commits)
        // L'horloge repart de la dernière écriture.
        now = 1_500; g.add(listOf(4))
        assertEquals(1, commits.size)
    }

    @Test fun aroundEcritLeResteEnFin() = runBlocking {
        val g = group(rows = 100)
        g.around { g.add(listOf(1, 2)); g.add(listOf(3)) }
        assertEquals(listOf(listOf(1, 2, 3)), commits)
    }

    @Test fun aroundEcritCeQuiEstLuMemeEnCasDErreur() = runBlocking {
        val g = group(rows = 100)
        val r = runCatching { g.around { g.add(listOf(7, 8)); error("coupure") } }
        assertTrue(r.isFailure)
        assertEquals(listOf(listOf(7, 8)), commits)
    }

    @Test fun lotVideIgnore() = runBlocking {
        val g = group(rows = 1)
        g.add(emptyList()); g.flush()
        assertTrue(commits.isEmpty())
    }
}
