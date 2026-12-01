package com.ultratv.tv.nativeapp.i18n

import com.ultratv.tv.nativeapp.R

/*
 * Versions d'un titre (« Version · N disponibles », panneau « Toutes les versions »).
 * Fichier à part pour ne pas toucher à [DesignStrings].
 */

/** « Version · 4 disponibles ». */
fun DesignStrings.versionsTitle(n: Int) = tx(R.string.ver_title, n)

/** « Toutes (5) › » (« ‹ » en arabe). */
fun DesignStrings.versionAllChip(n: Int) = tx(R.string.ver_all, n)

val DesignStrings.versionQualityUnknown get() = tx(R.string.ver_quality_unknown)

/** Mention lue par le lecteur d'écran sur la version choisie. */
val DesignStrings.versionChipSelected get() = tx(R.string.ver_chip_selected)

val DesignStrings.versionPanelTitle get() = tx(R.string.ver_panel_title)

/** « 5 copies de ce film dans votre liste » / « … de cette série … ». */
fun DesignStrings.versionPanelCount(n: Int, series: Boolean) = tx(if (series) R.string.ver_panel_count_series else R.string.ver_panel_count_movie, n)

/** « OK choisit la version, Retour ferme. Le choix est retenu pour ce film. » */
fun DesignStrings.versionPanelHint(series: Boolean) = tx(if (series) R.string.ver_panel_hint_series else R.string.ver_panel_hint_movie)

/** « Vu à 40 % ». */
fun DesignStrings.versionSeen(percent: Int) = tx(R.string.ver_seen, percent)

/** Fiche série : « Les saisons et épisodes suivent la version choisie. » */
val DesignStrings.versionSeriesNote get() = tx(R.string.ver_series_note)

/** Fiche série : « version 4K » ajouté au compteur d'épisodes. */
fun DesignStrings.versionEpisodesSuffix(quality: String) = tx(R.string.ver_episodes_suffix, quality)
