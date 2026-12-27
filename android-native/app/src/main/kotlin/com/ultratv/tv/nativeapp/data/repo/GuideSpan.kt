package com.ultratv.tv.nativeapp.data.repo

/**
 * Étendue du guide (#341) : jours à venir téléchargés, et jours passés gardés pour les chaînes avec replay. Plus de jours =
 * guide plus long à télécharger et base plus grosse, d'où le choix laissé à l'utilisateur ; [NORMAL] = comportement d'origine.
 *
 * L'adresse xmltv.php reste celle d'avant : avec `prev_days` / `next_days`, un vrai panneau ne rendait plus aucun programme
 * (essai du 27/12/2026). L'étendue ne règle que ce qui est GARDÉ du guide reçu.
 */
enum class GuideSpan(val key: String, val aheadDays: Int, val pastDays: Int) {
    NORMAL("normal", 1, EpgRetention.MAX_ARCHIVE_DAYS),
    THREE("3", 3, EpgRetention.MAX_ARCHIVE_DAYS),
    WEEK("7", 7, 15);

    /** Fin de la fenêtre lue : 24 h en normal ; sinon jusqu'au bout du dernier jour proposé par le guide. */
    fun untilMs(nowMs: Long): Long = nowMs + (if (this == NORMAL) 1 else aheadDays + 1) * EpgRetention.DAY_MS

    companion object {
        fun parse(raw: String?): GuideSpan = entries.firstOrNull { it.key == raw } ?: NORMAL
    }
}
