package com.ultratv.tv.nativeapp.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * 24 → 25 : colonnes `groupKey` (vide jusqu'au remplissage différé), `repScore`, `repAll`, `repCat` sur films et séries, plus leurs index.
 * Aucune ligne n'est réécrite : chaque copie reste visible (repAll = repCat = 1) ; la recherche plein texte reste intacte.
 */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class VersionGroupMigration25Test {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UltraDb::class.java, emptyList(), FrameworkSQLiteOpenHelperFactory())

    @Test fun migrate24to25_colonnesParDefaut_lignesEtRechercheIntactes() {
        helper.createDatabase("p25", 24).apply {
            execSQL("INSERT INTO movie (providerId, remoteId, name, streamUrl, title, sortKey, lang, addedKey) VALUES (1, '9', 'Orbite basse 4K', 'u', 'Orbite basse', 'orbite basse', '', 1700000000)")
            execSQL("INSERT INTO series (providerId, remoteId, name, title, sortKey, lang, addedKey) VALUES (1, '5', 'Marée haute', 'Marée haute', 'maree haute', '', 77)")
            close()
        }
        val db = helper.runMigrationsAndValidate("p25", 25, true, MIGRATION_24_25)
        db.query("SELECT groupKey, repScore, repAll, repCat, addedKey FROM movie WHERE remoteId = '9'").use {
            assertTrue(it.moveToFirst()); assertEquals("", it.getString(0)); assertEquals(0, it.getInt(1)); assertEquals(1, it.getInt(2)); assertEquals(1, it.getInt(3)); assertEquals(1_700_000_000L, it.getLong(4))
        }
        db.query("SELECT groupKey, repAll, repCat FROM series WHERE remoteId = '5'").use { assertTrue(it.moveToFirst()); assertEquals("", it.getString(0)); assertEquals(1, it.getInt(1)); assertEquals(1, it.getInt(2)) }
        db.query("SELECT m.remoteId FROM movie m JOIN movie_fts ON m.id = movie_fts.docid WHERE movie_fts MATCH 'orbite*'").use { assertTrue(it.moveToFirst()); assertEquals("9", it.getString(0)) }
        db.query("SELECT name FROM sqlite_master WHERE type = 'index' AND name IN ('index_movie_providerId_groupKey', 'index_movie_providerId_repAll', 'index_series_providerId_groupKey', 'index_series_providerId_repAll')").use {
            assertEquals(4, it.count)
        }
        db.execSQL("UPDATE movie SET groupKey = 'orbite basse|0', repAll = 0 WHERE remoteId = '9'")
        db.query("SELECT repAll FROM movie").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
    }

    /** Chaîne complète depuis la version 24 publiée : toutes les migrations suivantes s'enchaînent sans toucher aux autres tables. */
    @Test fun migrationsEnchainees_24vers25_laListeNAjouteQueCelleDesGroupes() {
        val added = ALL_MIGRATIONS.filter { it.startVersion >= 24 }
        assertEquals(listOf(24 to 25), added.map { it.startVersion to it.endVersion })
    }
}
