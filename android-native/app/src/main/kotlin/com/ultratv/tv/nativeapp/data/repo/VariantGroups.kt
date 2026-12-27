package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ChannelVariantRow

/**
 * « Regrouper les qualités » (#347) : dans une catégorie du Direct, une seule ligne par chaîne (même titre nettoyé et même
 * langue, comme « Autres qualités »). La ligne gardée est la meilleure qualité ; les autres se choisissent dans le menu de
 * la chaîne ou dans le lecteur. Logique pure, testée à part.
 *
 * Regroupement PAR SECTION (entre deux séparateurs) : une section « FHD » du fournisseur ne se vide pas au profit de « 4K ».
 * Une chaîne verrouillée n'est jamais regroupée : elle ne doit ni disparaître, ni cacher les versions libres.
 *
 * @property repOf identifiant de chaque ligne masquée → identifiant de la ligne gardée.
 * @property repKeyOf idem avec les identifiants du fournisseur (retour du plein écran sur la bonne ligne).
 */
data class VariantGroups(val repOf: Map<Long, Long>, val repKeyOf: Map<String, String>) {
    companion object {
        val NONE = VariantGroups(emptyMap(), emptyMap())
        private const val SECOND_CHOICE = ChannelNameParser.F_BACKUP or ChannelNameParser.F_LQ

        /** [rows] dans l'ordre naturel de la catégorie, séparateurs compris. */
        fun build(rows: List<ChannelVariantRow>, isLocked: (String) -> Boolean): VariantGroups {
            val repOf = HashMap<Long, Long>()
            val repKeyOf = HashMap<String, String>()
            val section = LinkedHashMap<Pair<String, String>, MutableList<ChannelVariantRow>>()
            fun close() {
                for (g in section.values) if (g.size > 1) {
                    // À qualité égale : jamais un flux de secours ; sinon le premier du fournisseur.
                    val rep = g.maxWith(compareBy<ChannelVariantRow> { it.quality }.thenBy { if (it.flags and SECOND_CHOICE == 0) 1 else 0 }.thenByDescending { g.indexOf(it) })
                    for (r in g) if (r.id != rep.id) { repOf[r.id] = rep.id; repKeyOf[r.remoteId] = rep.remoteId }
                }
                section.clear()
            }
            for (r in rows) when {
                r.isSeparator -> close()
                r.title.isBlank() || isLocked(r.remoteId) -> Unit
                else -> section.getOrPut(r.title to r.lang) { ArrayList(4) } += r
            }
            close()
            return if (repOf.isEmpty()) NONE else VariantGroups(repOf, repKeyOf)
        }
    }
}
