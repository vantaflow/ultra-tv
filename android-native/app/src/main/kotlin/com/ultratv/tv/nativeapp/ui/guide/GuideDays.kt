package com.ultratv.tv.nativeapp.ui.guide

import androidx.compose.runtime.staticCompositionLocalOf
import com.ultratv.tv.nativeapp.data.repo.EpgRetention
import com.ultratv.tv.nativeapp.data.repo.GuideSpan

/** Étendue du guide choisie dans les Réglages (#341). */
val LocalGuideSpan = staticCompositionLocalOf { GuideSpan.NORMAL }

/**
 * Jours proposés par le guide (#248) : du plus ancien jour d'archive des chaînes de la source (hier si aucune archive)
 * jusqu'au dernier jour téléchargé ([GuideSpan]). Avant #341, « après-demain » était proposé alors que l'appli n'en gardait
 * jamais les programmes. Puces de jours et touches ⏪ / ⏩ suivent les mêmes bornes. Logique pure, testée à part.
 */
object GuideDays {
    /** Premier jour (décalage négatif) d'après la plus longue archive de la source, en jours. */
    fun firstDay(maxArchiveDays: Int, span: GuideSpan): Int = -EpgRetention.archiveDays(maxArchiveDays, span.pastDays).coerceAtLeast(1)

    fun days(firstDay: Int, lastDay: Int): IntRange = firstDay..lastDay

    /** ⏪ / ⏩ : jour précédent / suivant, borné. */
    fun step(day: Int, forward: Boolean, firstDay: Int, lastDay: Int): Int = (day + if (forward) 1 else -1).coerceIn(firstDay, lastDay)

    /** Jour affiché encore proposé (source changée, archive ou guide plus courts) ; sinon retour à aujourd'hui. */
    fun valid(day: Int, firstDay: Int, lastDay: Int): Int = if (day in days(firstDay, lastDay)) day else 0
}
