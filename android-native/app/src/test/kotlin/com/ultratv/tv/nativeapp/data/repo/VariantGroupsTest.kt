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
}
