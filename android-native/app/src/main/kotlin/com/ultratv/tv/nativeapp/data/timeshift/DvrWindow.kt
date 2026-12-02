package com.ultratv.tv.nativeapp.data.timeshift

/**
 * Fenêtre de retour arrière exposée par le flux lui-même (direct HLS / DASH « DVR ») : pause et sauts se font dans le
 * lecteur, sans tampon local ni seconde connexion. [durationMs] : largeur de la fenêtre ; [positionMs] : position de
 * lecture depuis son début (la fin = le direct).
 */
data class DvrWindow(val durationMs: Long, val positionMs: Long)

/** Arithmétique de la pause du direct par fenêtre DVR. Pur. */
object DvrMath {
    /** Fenêtre minimale pour proposer la pause par le flux (en dessous : trop courte pour reculer utilement). */
    const val MIN_WINDOW_MS = 60_000L

    /** Marge gardée au début de la fenêtre : elle glisse pendant la pause, une position collée au bord en sortirait. */
    const val START_MARGIN_MS = 5_000L

    fun usable(w: DvrWindow?): Boolean = w != null && w.durationMs >= MIN_WINDOW_MS

    /** Position après un saut de [deltaSec], bornée à la fenêtre (marge au début, le direct à la fin). */
    fun jump(w: DvrWindow, deltaSec: Int): Long =
        (w.positionMs + deltaSec * 1_000L).coerceIn(minOf(START_MARGIN_MS, w.durationMs), w.durationMs)

    /** Retard sur le direct, en secondes. */
    fun behindLiveSec(w: DvrWindow): Int = ((w.durationMs - w.positionMs).coerceAtLeast(0) / 1_000).toInt()

    fun windowSec(w: DvrWindow): Int = (w.durationMs.coerceAtLeast(0) / 1_000).toInt()

    /** Vrai si la lecture approche du bord de début (la fenêtre a glissé pendant la pause) : il faut la ramener. */
    fun nearStart(w: DvrWindow): Boolean = w.positionMs < START_MARGIN_MS / 2
}
