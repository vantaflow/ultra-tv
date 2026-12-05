package com.ultratv.tv.nativeapp.data.repo

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryPurgeTest {
    @Test fun purgeParLots_jusquaEpuisement_parPaquetsDIdentifiants() = runBlocking {
        // 1 000 catégories → 2 paquets de 500 ; 700 lignes dans le premier, 0 dans le second.
        val ids = (1..1000).map { "c$it" }
        var left = 700
        val calls = ArrayList<Pair<Int, Int>>()
        CategoryPurge.run(ids) { chunk, limit ->
            val n = if (chunk.first() == "c1") minOf(left, limit).also { left -= it } else 0
            calls += chunk.size to n; n
        }
        assertEquals(0, left)
        // 300 + 300 + 100 (< lot : fin du paquet), puis 0 pour le second paquet.
        assertEquals(listOf(500 to 300, 500 to 300, 500 to 100, 500 to 0), calls)
    }

    @Test fun rienAPurger_unSeulAppelParPaquet() = runBlocking {
        var calls = 0
        CategoryPurge.run(listOf("a", "b")) { _, _ -> calls++; 0 }
        assertEquals(1, calls)
        CategoryPurge.run(emptyList()) { _, _ -> calls++; 0 }
        assertEquals(1, calls)
    }
}
