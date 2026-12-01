package com.ultratv.tv.nativeapp.ui.catalog

/** Source des catégories des écrans Films / Séries. */
enum class CategorySource(val key: String) {
    GENRES("genres"), PROVIDER("provider");

    companion object { fun parse(raw: String?) = entries.firstOrNull { it.key == raw } ?: PROVIDER }
}

/** Affichage : liste de catégories + grille (TV) ou rangées par catégorie (affichage d'origine, toujours utilisé en tactile). */
enum class CatalogLayout(val key: String) {
    SPLIT("split"), ROWS("rows");

    companion object { fun parse(raw: String?) = entries.firstOrNull { it.key == raw } ?: SPLIT }
}

/** Réglages mémorisés des écrans Films / Séries (hors tri, porté par [CatalogFilter]). */
data class CatalogLayoutPrefs(val source: CategorySource = CategorySource.GENRES, val layout: CatalogLayout = CatalogLayout.SPLIT, val columns: Int = 0)

/** Logique pure de l'écran : nombre de colonnes, rotation des choix de la barre. Testée à part. */
object CatalogLayoutRules {
    /** Colonnes proposées : 0 = Auto, sinon 4 / 5 / 6. */
    val COLUMN_CHOICES = listOf(0, 4, 5, 6)
    const val AUTO_SPLIT = 7
    const val AUTO_ROWS = 7

    /** Colonnes de la grille. Tactile : toujours adaptatif ([touchColumns]). Sinon réglage explicite, ou 5 (liste + grille) / 7 (rangées). */
    fun columns(setting: Int, split: Boolean, touch: Boolean, touchColumns: Int): Int = when {
        touch -> touchColumns
        setting in 4..6 -> setting
        split -> AUTO_SPLIT
        else -> AUTO_ROWS
    }

    /** Libellé « Auto (7) » : colonne choisie, ou celle que l'automatique retient. */
    fun effectiveForLabel(setting: Int, split: Boolean): Int = columns(setting, split, false, 0)

    /** Élément suivant d'une liste, en boucle (choix par pastilles à OK). Valeur absente : le premier. */
    fun <T> next(options: List<T>, current: T): T {
        val i = options.indexOf(current)
        return options[(i + 1).mod(options.size)]
    }

    /** Première ligne de la grille : ▲ y revient à la catégorie choisie de la bande. */
    fun isFirstRow(index: Int, columns: Int) = columns > 0 && index in 0 until columns

    /** Agrandissement maximal d'une affiche TV focalisée (voir PosterCellTv). */
    const val POSTER_FOCUS_SCALE = 1.15f

    /**
     * Débordement d'une affiche focalisée de largeur [cellWidth] (même unité que [outline]) : moitié de l'agrandissement
     * plus le contour décalé. Horizontal sur la largeur, vertical sur la hauteur (2:3). La grille garde cette marge sur
     * ses bords, sinon l'affiche agrandie est rognée.
     */
    fun focusOverflowX(cellWidth: Float, outline: Float) = cellWidth * (POSTER_FOCUS_SCALE - 1f) / 2f + outline
    fun focusOverflowY(cellWidth: Float, outline: Float) = cellWidth * 1.5f * (POSTER_FOCUS_SCALE - 1f) / 2f + outline

    /**
     * Défilement pour amener un élément (bornes [offset], [size]) dans une zone de taille [container] en gardant [margin]
     * libre de chaque côté : 0 si l'élément et sa marge sont déjà visibles. Si l'élément et sa marge ne tiennent pas, on
     * aligne son début (marge comprise).
     */
    fun scrollWithMargin(offset: Float, size: Float, container: Float, margin: Float): Float {
        val start = offset - margin
        val end = offset + size + margin
        return when {
            start >= 0f && end <= container -> 0f
            start < 0f || end - start > container -> start
            else -> end - container
        }
    }
}
