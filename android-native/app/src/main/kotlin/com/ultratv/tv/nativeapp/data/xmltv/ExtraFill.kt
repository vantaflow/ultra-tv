package com.ultratv.tv.nativeapp.data.xmltv

import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.repo.EpgRetention
import com.ultratv.tv.nativeapp.data.repo.GuideSpan

/**
 * Ce que le guide complémentaire remplit. Étendue normale : seulement les chaînes sans aucun programme, comme avant. 3 ou 7
 * jours (#341) : aussi la SUITE des chaînes dont le guide s'arrête trop tôt. Vu sur box : un fournisseur n'envoie que 24 h,
 * et le complément, ignorant toute chaîne déjà servie, ne la prolongeait jamais. Les programmes de la source ne sont ni
 * remplacés ni recouverts : le complément commence après le dernier. Logique pure, testée à part.
 *
 * @param ends fin du dernier programme connu, par chaîne ayant encore des programmes
 */
class ExtraFill(private val ends: Map<Long, Long>, private val span: GuideSpan, private val nowMs: Long) {
    fun wants(channelId: Long): Boolean {
        val end = ends[channelId] ?: return true
        // Dernière journée incomplète tolérée : un guide qui couvre déjà les jours demandés n'est pas relu.
        return span != GuideSpan.NORMAL && end < nowMs + span.aheadDays * EpgRetention.DAY_MS
    }

    fun keep(e: EpgEntity): Boolean = ends[e.channelId].let { it == null || e.startMs >= it }
}
