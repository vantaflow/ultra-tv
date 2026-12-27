package com.ultratv.tv.nativeapp.ui.guide

import androidx.compose.runtime.staticCompositionLocalOf
import com.ultratv.tv.nativeapp.data.repo.EpgRetention
import com.ultratv.tv.nativeapp.data.repo.GuideSpan

/** Étendue du guide choisie dans les Réglages (#341). */
val LocalGuideSpan = staticCompositionLocalOf { GuideSpan.NORMAL }

/** Guide enregistré pour la source : plus longue archive des chaînes (jours), fins du premier et du dernier programme. */
data class GuideExtent(val archiveDays: Int = 0, val firstEndMs: Long? = null, val lastEndMs: Long? = null)

/**
 * Jours proposés par le guide (#248, #341) : seulement ceux dont la soirée a des programmes, dans les limites de l'archive des
 * chaînes et de l'étendue choisie. Avant, « après-demain » était toujours proposé et toujours vide ; et un fournisseur
 * peut envoyer moins de jours que demandé. Hier et demain restent toujours proposés. Logique pure, testée à part.
 */
object GuideDays {
    fun bounds(e: GuideExtent, span: GuideSpan, nowMs: Long): IntRange {
        val oldest = -EpgRetention.archiveDays(e.archiveDays, span.pastDays)
        val first = (oldest..-1).firstOrNull { d -> e.firstEndMs != null && guideWindowStart(nowMs, d) + GUIDE_WINDOW_MS > e.firstEndMs } ?: -1
        val last = (span.aheadDays downTo 1).firstOrNull { d -> e.lastEndMs != null && guideWindowStart(nowMs, d) < e.lastEndMs } ?: 1
        return first..last
    }

    fun days(firstDay: Int, lastDay: Int): IntRange = firstDay..lastDay

    /** ⏪ / ⏩ : jour précédent / suivant, borné. */
    fun step(day: Int, forward: Boolean, firstDay: Int, lastDay: Int): Int = (day + if (forward) 1 else -1).coerceIn(firstDay, lastDay)

    /** Jour affiché encore proposé (source changée, archive ou guide plus courts) ; sinon retour à aujourd'hui. */
    fun valid(day: Int, firstDay: Int, lastDay: Int): Int = if (day in days(firstDay, lastDay)) day else 0
}
