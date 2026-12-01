package com.ultratv.tv.nativeapp.data.versions

import com.ultratv.tv.nativeapp.data.repo.VersionQuality

/**
 * Une copie (version) d'un film ou d'une série : celle d'une catégorie du fournisseur. Données brutes, rien d'inventé :
 * [quality] n'est lue que dans le nom ou le nom de la catégorie, [lang] vient de la colonne `lang` (« » = inconnue).
 * [progressMs] / [durationMs] / [watchedAt] : progression PROPRE à cette copie pour le profil (film : sa lecture ; série : son dernier épisode).
 */
data class VersionOption(
    val entityId: Long,
    val remoteId: String,
    val categoryId: String?,
    val categoryName: String?,
    val lang: String,
    val quality: VersionQuality,
    /** « 5.1 » / « 7.1 » si le nom ou la catégorie l'annonce, sinon null. */
    val audio: String?,
    val hasPoster: Boolean,
    val progressMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchedAt: Long = 0L,
    /** Durée du film en minutes si la liste la donne (null sinon : rien n'est inventé). */
    val runtimeMin: Int? = null,
) {
    /** Copie commencée (au moins une position de lecture enregistrée). */
    val started: Boolean get() = progressMs > 0L

    /** « Vu à 40 % » : seulement si la durée est connue et la copie commencée ; null sinon. */
    val seenPercent: Int? get() = if (started && durationMs > 0L) (progressMs * 100 / durationMs).toInt().coerceIn(1, 99) else null
}

/** Les versions d'un titre et celle présélectionnée. */
data class VersionSet(val groupKey: String, val options: List<VersionOption>, val selected: VersionOption) {
    /** Une seule copie : aucune rangée de versions. */
    val isSingle: Boolean get() = options.size < 2
}

/** Logique PURE du choix de version (testée à part). */
object VersionLogic {
    /** Au plus ce nombre de puces de version sur la fiche ; au-delà, la puce « Toutes (N) › » ouvre le panneau. */
    const val MAX_CHIPS = 3

    /** Même ordre que le représentant SQL ([com.ultratv.tv.nativeapp.data.db.refreshGroupReps]) : affiche, meilleure qualité, plus petit id. */
    private val REPRESENTATIVE = compareByDescending<VersionOption> { it.hasPoster }.thenByDescending { it.quality.rank }.thenBy { it.entityId }

    /** Ordre d'affichage : meilleure qualité d'abord, puis plus petit identifiant (stable d'une ouverture à l'autre). */
    private val DISPLAY = compareByDescending<VersionOption> { it.quality.rank }.thenBy { it.entityId }

    fun displayOrder(options: List<VersionOption>): List<VersionOption> = options.sortedWith(DISPLAY)

    fun representative(options: List<VersionOption>): VersionOption? = options.minWithOrNull(REPRESENTATIVE)

    /**
     * Version présélectionnée à l'ouverture : le choix retenu pour ce titre s'il existe encore, sinon la copie qui a de la
     * progression (la plus récemment regardée), sinon le représentant du groupe.
     */
    fun preselect(options: List<VersionOption>, saved: String?): VersionOption? {
        if (options.isEmpty()) return null
        saved?.let { rid -> options.firstOrNull { it.remoteId == rid } }?.let { return it }
        options.filter { it.started }.maxWithOrNull(compareBy<VersionOption> { it.watchedAt }.thenByDescending { it.entityId })?.let { return it }
        return representative(options)
    }

    /** Emplacements de la rangée de versions, puce « Toutes » comprise : fiche film (4), colonne gauche de la fiche série (3). */
    const val FILM_SLOTS = MAX_CHIPS + 1
    const val SERIES_SLOTS = 3

    /**
     * Puces affichées sur la fiche : toutes les copies si elles tiennent dans [slots] emplacements, sinon [slots] - 1 copies dans
     * l'ordre d'affichage (la dernière place va à « Toutes (N) »). La version choisie est toujours visible : absente des premières,
     * elle prend la place de la dernière puce.
     */
    fun chips(options: List<VersionOption>, selectedRemoteId: String?, slots: Int = FILM_SLOTS): List<VersionOption> {
        val ordered = displayOrder(options)
        if (ordered.size <= slots) return ordered
        val top = ordered.take((slots - 1).coerceAtLeast(1))
        if (selectedRemoteId == null || top.any { it.remoteId == selectedRemoteId }) return top
        val sel = ordered.first { it.remoteId == selectedRemoteId }
        return top.dropLast(1) + sel
    }

    /** Puce « Toutes (N) › » : seulement si les copies ne tiennent pas toutes dans [slots] emplacements. */
    fun showAllChip(count: Int, slots: Int = FILM_SLOTS): Boolean = count > slots

    private val AUDIO = Regex("""(?<![\d.])([57])\.1(?![\d])""")

    /** « 5.1 » / « 7.1 » annoncé par un texte (nom du titre, nom de la catégorie), sinon null. */
    fun audioIn(vararg texts: String?): String? = texts.firstNotNullOfOrNull { t -> t?.let { AUDIO.find(it) }?.let { "${it.groupValues[1]}.1" } }
}
