package com.ultratv.tv.nativeapp.data.repo

/**
 * Qualité d'une copie d'un titre, lue dans le NOM du fournisseur puis, à défaut, dans le NOM de sa catégorie (« Films 4K »).
 * Jamais inventée : sans mention reconnue, [UNKNOWN]. Sert à choisir le représentant d'un groupe (8K > 4K > FHD > HD > SD > inconnue)
 * et à l'étiquette des puces de version. Logique pure, testée à part.
 */
enum class VersionQuality(val rank: Int, val label: String?) {
    UNKNOWN(0, null), SD(1, "SD"), HD(2, "HD"), FHD(3, "Full HD"), UHD4K(4, "4K"), UHD8K(5, "8K");

    companion object {
        private val q8k = Regex("""(?i)(?<![\p{L}\p{N}])(8K|4320p)(?![\p{L}\p{N}])""")
        private val q4k = Regex("""(?i)(?<![\p{L}\p{N}])(4K|UHD|2160p)(?![\p{L}\p{N}])""")
        private val qfhd = Regex("""(?i)(?<![\p{L}\p{N}])(FHD|FULL[ _-]?HD|1080[pi])(?![\p{L}\p{N}])""")
        private val qhd = Regex("""(?i)(?<![\p{L}\p{N}])(HD|HDRIP|720p)(?![\p{L}\p{N}])""")
        private val qsd = Regex("""(?i)(?<![\p{L}\p{N}])(SD|480p|576p|DVDRIP)(?![\p{L}\p{N}])""")

        /** Qualité annoncée par un seul texte (nom de titre ou de catégorie), ou [UNKNOWN]. */
        fun inText(text: String?): VersionQuality {
            // NFKC : les catégories écrivent souvent la qualité en lettres décoratives (« ⁴ᴷ ³⁸⁴⁰ᴾ » → « 4K 3840P »).
            val t = java.text.Normalizer.normalize(text ?: return UNKNOWN, java.text.Normalizer.Form.NFKC)
            return when {
                q8k.containsMatchIn(t) -> UHD8K
                q4k.containsMatchIn(t) -> UHD4K
                qfhd.containsMatchIn(t) -> FHD
                qhd.containsMatchIn(t) -> HD
                qsd.containsMatchIn(t) -> SD
                else -> UNKNOWN
            }
        }

        /** Qualité d'une copie : le nom du titre d'abord, le nom de sa catégorie ensuite. */
        fun of(name: String, categoryName: String?): VersionQuality =
            inText(name).takeIf { it != UNKNOWN } ?: inText(categoryName)

        /**
         * Score de représentant d'un groupe, stocké en colonne (`repScore`) : affiche d'abord (+10), puis qualité lue dans le nom
         * (la qualité de la catégorie n'est connue qu'à l'affichage). Le plus grand gagne, à égalité le plus petit identifiant.
         */
        fun score(poster: String?, name: String): Int = (if (poster.isNullOrBlank()) 0 else 10) + inText(name).rank
    }
}
