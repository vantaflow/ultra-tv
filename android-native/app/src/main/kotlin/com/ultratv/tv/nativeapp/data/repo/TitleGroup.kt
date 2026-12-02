package com.ultratv.tv.nativeapp.data.repo

/**
 * Regroupement des exemplaires d'un même film / d'une même série : les listes IPTV les rangent en plusieurs copies
 * (4K / HD, VF / VOSTFR / MULTI, deux catégories, préfixe fournisseur « AMZ: », « NF: »). Logique PURE, testée à part.
 *
 * Clé = titre nettoyé ([TitleCleaner]), sans préfixe fournisseur ni mention de qualité / de langue en tête ou en queue,
 * minuscules, sans accents ni ponctuation, article initial retiré (comme [SearchRank.titleKey]), suivi de l'année.
 *
 * RÈGLE DE L'ANNÉE : l'année (champ `year` du fournisseur, sinon « (2021) » du nom) fait partie de la clé quand elle est connue ;
 * une copie SANS année forme son propre groupe (suffixe « |0 »). Choix volontairement prudent : deux homonymes d'années
 * différentes ne fusionnent jamais, et une copie sans année ne se colle pas à un homonyme au hasard. Limite assumée : « X (2021) »
 * et « X » sans année restent deux GROUPES (dans les rangées, [com.ultratv.tv.nativeapp.data.versions.BestCopies] les réunit
 * quand une seule année existe pour ce titre). Films et séries ne sont jamais mélangés (la clé vit dans deux tables).
 */
object TitleGroup {
    /** Mentions de qualité, de langue et de source retirées en tête / en queue du titre (jamais au milieu). */
    private val TAGS = setOf(
        "multi", "vostfr", "vost", "vf", "vff", "vfq", "vfi", "vo", "truefrench", "french", "subbed", "dubbed",
        "4k", "8k", "uhd", "fhd", "hd", "sd", "hevc", "x265", "x264", "h265", "h264", "bluray", "bdrip", "webrip", "hdrip", "dvdrip", "hdtv",
        "1080p", "720p", "2160p", "480p", "fullhd", "hdr", "hdr10", "dv", "remux", "web", "webdl",
    )

    /** Préfixes de plateforme plus longs que 4 lettres (« NETFLIX: X ») ; les codes courts (« AMZ: », « NF: », « DSNP: ») passent par [SHORT_PREFIX]. */
    private val LONG_PREFIXES = setOf("netflix", "disney", "amazon", "prime", "apple", "hulu", "peacock", "paramount", "canal", "france")
    private val SHORT_PREFIX = Regex("""^([A-Za-z0-9+]{1,4}):\s+(?=\S)""")
    private val LONG_PREFIX = Regex("""^([A-Za-z]{5,10}):\s+(?=\S)""")

    /** Retire un préfixe de fournisseur « AMZ: » / « NF: » / « NETFLIX: » (tout en majuscules pour un code court, ou plateforme connue). */
    internal fun stripProviderPrefix(raw: String): String {
        var s = raw.trim()
        repeat(2) {
            val short = SHORT_PREFIX.find(s)
            if (short != null && short.groupValues[1].let { p -> p == p.uppercase() && p.any { c -> c.isLetter() } }) {
                s = s.substring(short.range.last + 1).trimStart(); return@repeat
            }
            val long = LONG_PREFIX.find(s)
            if (long != null && long.groupValues[1].lowercase() in LONG_PREFIXES) { s = s.substring(long.range.last + 1).trimStart(); return@repeat }
        }
        return s
    }

    private val TRAILING_BRACKETS = Regex("""\s*\[[^\]]*]\s*$""")
    private val TRAILING_DASH_YEAR = Regex("""\s[-–]\s*((?:19|20)\d{2})\s*$""")

    /**
     * Fin de nom propre à certains fournisseurs : mentions entre crochets (« [MULTI-SUB] », « [4K] ») et année après un tiret
     * (« Learning You - 2026 »). Renvoie le nom sans elles et l'année lue. Seule une année APRÈS UN TIRET est lue : « Blade Runner
     * 2049 » ou « 1917 » gardent leur titre.
     */
    internal fun stripSuffixes(raw: String): Pair<String, Int?> {
        var s = raw.trim()
        while (true) {
            val m = TRAILING_BRACKETS.find(s) ?: break
            if (m.range.first == 0) break
            s = s.substring(0, m.range.first).trimEnd()
        }
        val y = TRAILING_DASH_YEAR.find(s)?.takeIf { it.range.first > 0 }
        return if (y != null) s.substring(0, y.range.first).trimEnd() to y.groupValues[1].toInt() else s to null
    }

    /** Titre replié (minuscules, sans accents ni ponctuation) sans mentions de qualité / langue aux deux bouts. */
    fun foldedTitle(rawName: String): String {
        val cleaned = TitleCleaner.clean(stripSuffixes(stripProviderPrefix(rawName)).first).title
        var words = FuzzySearch.tokens(cleaned)
        while (words.size > 1 && words.last() in TAGS) words = words.dropLast(1)
        while (words.size > 1 && words.first() in TAGS) words = words.drop(1)
        return words.joinToString(" ")
    }

    /**
     * Clé de regroupement : « titre replié sans article | année ». [name] est le nom BRUT du fournisseur ; [year] l'année connue
     * (null si absente : l'année du nom, « (2021) », est alors essayée). [isSeries] n'entre pas dans la clé (deux tables) mais
     * garde la signature explicite pour les appelants.
     */
    @Suppress("UNUSED_PARAMETER")
    fun keyOf(name: String, year: Int?, isSeries: Boolean): String {
        val title = foldedTitle(name)
        val base = SearchRank.titleKey(title).ifEmpty { title }.ifEmpty { name.trim().lowercase() }
        val (bare, dashYear) = stripSuffixes(stripProviderPrefix(name))
        val y = year?.takeIf { it in 1870..2100 } ?: TitleCleaner.clean(bare).year?.takeIf { it in 1870..2100 } ?: dashYear?.takeIf { it in 1870..2100 } ?: 0
        return "$base|$y"
    }
}
