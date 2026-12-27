package com.ultratv.tv.nativeapp.data.repo

/**
 * Étendue du guide (#341) : jours à venir téléchargés, et jours passés gardés pour les chaînes avec replay. Plus de jours =
 * guide plus long à télécharger et base plus grosse, d'où le choix laissé à l'utilisateur ; [NORMAL] = comportement d'origine.
 */
enum class GuideSpan(val key: String, val aheadDays: Int, val pastDays: Int) {
    NORMAL("normal", 1, EpgRetention.MAX_ARCHIVE_DAYS),
    THREE("3", 3, EpgRetention.MAX_ARCHIVE_DAYS),
    WEEK("7", 7, 15);

    /** Fin de la fenêtre lue : 24 h en normal ; sinon jusqu'au bout du dernier jour proposé par le guide. */
    fun untilMs(nowMs: Long): Long = nowMs + (if (this == NORMAL) 1 else aheadDays + 1) * EpgRetention.DAY_MS

    /**
     * Paramètres ajoutés à l'adresse xmltv.php d'Xtream : certains panneaux n'envoient que les jours demandés, les autres
     * les ignorent. Rien en normal : la requête reste celle d'avant.
     */
    fun xtreamQuery(): String = if (this == NORMAL) "" else "&prev_days=$pastDays&next_days=${aheadDays + 1}"

    companion object {
        fun parse(raw: String?): GuideSpan = entries.firstOrNull { it.key == raw } ?: NORMAL
    }
}
