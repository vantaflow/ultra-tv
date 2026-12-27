package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ChannelVariantRow
import org.junit.Assert.assertEquals
import org.junit.Test

/** « Regrouper les qualités » (#347) : une ligne par chaîne, sans rien perdre d'autre. */
class VariantGroupsTest {
    private fun ch(id: Long, title: String, q: Int, flags: Int = 0, lang: String = "fr") = ChannelVariantRow(id, "r$id", title, lang, q, flags, false)
    private fun sep(id: Long) = ChannelVariantRow(id, "r$id", "SECTION", "", 0, 0, true)
    private fun build(vararg rows: ChannelVariantRow, locked: Set<String> = emptySet()) = VariantGroups.build(rows.toList()) { it in locked }

    @Test fun laMeilleureQualiteReste() {
        val g = build(ch(1, "Une", 1), ch(2, "Une", 3), ch(3, "Une", 2), ch(4, "Deux", 2))
        assertEquals(mapOf(1L to 2L, 3L to 2L), g.repOf)
        assertEquals(mapOf("r1" to "r2", "r3" to "r2"), g.repKeyOf)
    }

    @Test fun aQualiteEgale_pasLeSecours_puisLePremier() {
        assertEquals(mapOf(1L to 2L, 3L to 2L), build(ch(1, "Une", 3, ChannelNameParser.F_BACKUP), ch(2, "Une", 3), ch(3, "Une", 3)).repOf)
    }

    @Test fun autreLangueOuAutreSection_pasRegroupees() {
        assertEquals(VariantGroups.NONE, build(ch(1, "Une", 3), ch(2, "Une", 2, lang = "de")))
        assertEquals(VariantGroups.NONE, build(ch(1, "Une", 4), sep(2), ch(3, "Une", 3)))
    }

    @Test fun chaineVerrouillee_jamaisRegroupee() {
        assertEquals(mapOf(3L to 2L), build(ch(1, "Une", 4), ch(2, "Une", 3), ch(3, "Une", 2), locked = setOf("r1")).repOf)
    }

    /** Vu sur box : TF1 quittait la première place parce que sa meilleure qualité est rangée plus loin. */
    @Test fun laChaineGardeSaPlaceEtSonNumero() = kotlinx.coroutines.runBlocking {
        val g = build(ch(1, "TF1", 0), ch(2, "M6", 0), ch(3, "TF1", 4), ch(4, "TF1", 3))
        assertEquals(mapOf(1L to 3L), g.leadOf)
        assertEquals(listOf(1L, 2L), listOf(1L, 2L, 3L, 4L).filter(g::keeps))
        fun full(id: Long, num: Int) = com.ultratv.tv.nativeapp.data.db.ChannelEntity(id = id, providerId = 1, remoteId = "r$id", name = "TF1", logo = null, categoryId = "c", streamUrl = "u$id", num = num, seq = num)
        val shown = g.shown(full(1, 1)) { full(it, 30) }
        assertEquals(Triple(3L, 1, 1), Triple(shown.id, shown.num, shown.seq))
        assertEquals(2L, g.shown(full(2, 2)) { full(it, 30) }.id)
    }

    @Test fun meilleureQualiteDejaEnTete_rienADeplacer() {
        val g = build(ch(1, "Une", 4), ch(2, "Une", 3))
        assertEquals(emptyMap<Long, Long>(), g.leadOf)
        assertEquals(listOf(1L), listOf(1L, 2L).filter(g::keeps))
    }
}
