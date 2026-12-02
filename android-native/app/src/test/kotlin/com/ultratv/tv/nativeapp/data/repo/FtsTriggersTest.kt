package com.ultratv.tv.nativeapp.data.repo

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Réécriture en masse des chaînes (déclencheurs FTS retirés puis index reconstruit) : la recherche reste exacte. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FtsTriggersTest {
    private lateinit var db: UltraDb

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(org.robolectric.RuntimeEnvironment.getApplication() as Context, UltraDb::class.java)
            .allowMainThreadQueries().build()
    }

    @After fun tearDown() { db.close() }

    private fun ch(pid: Long, rid: String, name: String) = ChannelEntity(providerId = pid, remoteId = rid, name = name, logo = null, categoryId = "1", streamUrl = "http://h/$rid")

    private fun match(q: String): Set<String> =
        db.openHelper.readableDatabase.query("SELECT c.name FROM channel c WHERE c.id IN (SELECT docid FROM channel_fts WHERE channel_fts MATCH ?)", arrayOf<Any>(q)).use { c ->
            val s = HashSet<String>(); while (c.moveToNext()) s += c.getString(0); s
        }

    private fun triggers(): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name LIKE 'room_fts_content_sync_channel_fts_%'").use { it.moveToFirst(); it.getInt(0) }

    @Test fun reecritureEnMasse_rechercheExacteEtDeclencheursRemis() = runBlocking {
        db.channelDao().upsertAll(listOf(ch(1, "a", "Alpha Sport"), ch(1, "b", "Beta News"), ch(2, "z", "Zeta Kids")))
        assertEquals(setOf("Alpha Sport"), match("alpha"))
        db.withTransaction {
            FtsTriggers.drop(db.openHelper.writableDatabase, "channel")
            db.channelDao().deleteForProvider(1)
            db.channelDao().upsertAll(listOf(ch(1, "c", "Gamma Sport"), ch(1, "d", "Delta Movies")))
            FtsTriggers.restoreAndRebuild(db.openHelper.writableDatabase, "channel")
        }
        assertTrue(match("alpha").isEmpty())
        assertEquals(setOf("Gamma Sport"), match("sport"))
        assertEquals(setOf("Zeta Kids"), match("zeta"))   // autre source intacte
        assertEquals(4, triggers())
        // Déclencheurs remis : une écriture normale met de nouveau l'index à jour.
        db.channelDao().upsertAll(listOf(ch(2, "y", "Omega Live")))
        assertEquals(setOf("Omega Live"), match("omega"))
    }

    @Test fun echecDansLaTransaction_toutEstAnnule() = runBlocking {
        db.channelDao().upsertAll(listOf(ch(1, "a", "Alpha Sport")))
        runCatching {
            db.withTransaction {
                FtsTriggers.drop(db.openHelper.writableDatabase, "channel")
                db.channelDao().deleteForProvider(1)
                error("liste refusée")
            }
        }
        assertEquals(4, triggers())
        assertEquals(setOf("Alpha Sport"), match("alpha"))
    }
}
