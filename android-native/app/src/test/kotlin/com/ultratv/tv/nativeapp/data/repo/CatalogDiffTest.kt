package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogDiffTest {
    private fun ch(id: Long, rid: String, name: String = rid, url: String = "http://h/$rid") =
        ChannelEntity(id = id, providerId = 1, remoteId = rid, name = name, logo = null, categoryId = "c", streamUrl = url)

    @Test fun seulesLesDifferencesSontEcrites_idConserve() {
        val existing = listOf(ch(10, "a"), ch(11, "b"), ch(12, "c"), ch(13, "gone"), ch(14, ManualChannels.PREFIX + "x"))
        val incoming = listOf(ch(0, "a"), ch(0, "b", name = "B HD"), ch(0, "c"), ch(0, "new"))
        val plan = CatalogDiff.plan(existing, incoming)
        assertEquals(2, plan.unchanged)
        assertEquals(listOf("b" to 11L, "new" to 0L), plan.toWrite.map { it.remoteId to it.id })
        // Chaîne disparue supprimée ; chaîne manuelle jamais touchée.
        assertEquals(listOf(13L), plan.toDelete)
    }

    @Test fun playlistIdentique_aucuneEcriture() {
        val rows = (1..50).map { ch(it.toLong(), "r$it") }
        val plan = CatalogDiff.plan(rows, rows.map { it.copy(id = 0) })
        assertEquals(0, plan.writes)
        assertEquals(50, plan.unchanged)
    }

    @Test fun doublonDansLaPlaylist_premiereGagne() {
        val plan = CatalogDiff.plan(emptyList(), listOf(ch(0, "a", name = "1"), ch(0, "a", name = "2")))
        assertEquals(listOf("1"), plan.toWrite.map { it.name })
    }
}
