package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import java.text.Normalizer
import java.util.Locale

/**
 * Une seule entrée par œuvre dans la recherche : les fournisseurs listent le même film sous
 * « FR - X », « |FR| X », « [EN] X », « X 4K », « X MULTI »… La clé est le titre nettoyé
 * (préfixes, qualité, langue, année entre parenthèses retirés, accents/casse/ponctuation ignorés) + l'année.
 */
object SearchDedup {
    private val combining = Regex("\\p{Mn}+")
    private val punctuation = Regex("[^\\p{L}\\p{N}]+")

    /** Minuscules, sans accents, ponctuation → espaces ; arabe plié comme la recherche ([ArabicFold]). */
    fun fold(s: String): String =
        Normalizer.normalize(ArabicFold.fold(s), Normalizer.Form.NFD).replace(combining, "").lowercase(Locale.ROOT)
            .replace(punctuation, " ").trim()

    /** Titre canonique + année (nulle si inconnue) : la même clé que le regroupement des versions ([TitleGroup]). */
    fun key(rawName: String, knownYear: Int?): String = TitleGroup.keyOf(rawName, knownYear, false)

    /** Garde la première occurrence de chaque œuvre, en préférant celle qui a une affiche ; l'ordre d'origine est conservé. */
    fun <T> dedupe(items: List<T>, key: (T) -> String, hasPoster: (T) -> Boolean): List<T> {
        val best = LinkedHashMap<String, T>()
        for (it in items) {
            val k = key(it)
            val cur = best[k]
            if (cur == null || (!hasPoster(cur) && hasPoster(it))) best[k] = it
        }
        return best.values.toList()
    }

    fun movies(list: List<MovieEntity>) = dedupe(list, { key(it.name, it.year) }, { !it.poster.isNullOrBlank() })
    fun series(list: List<SeriesEntity>) = dedupe(list, { key(it.name, it.year) }, { !it.poster.isNullOrBlank() })
}
