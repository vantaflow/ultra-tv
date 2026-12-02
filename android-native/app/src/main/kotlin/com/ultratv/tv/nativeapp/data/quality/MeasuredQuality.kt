package com.ultratv.tv.nativeapp.data.quality

import com.ultratv.tv.nativeapp.data.repo.ChannelNameParser
import kotlin.math.roundToInt

/**
 * Qualité d'image MESURÉE pendant la lecture (résolution et cadence réelles du flux), par opposition à la qualité lue
 * dans le nom de la chaîne (« FHD », « 4K »…) que les fournisseurs écrivent souvent à tort.
 *
 * Valeur compacte : `niveau * 1000 + i/s` (niveau = [ChannelNameParser.Q_SD]..[ChannelNameParser.Q_8K], i/s = 0 si inconnu).
 */
object MeasuredQuality {
    private const val FPS_MAX = 240

    /**
     * Niveau d'après la taille de l'image : la hauteur, ou la largeur pour les formats cinéma (1920×800 reste du FHD).
     * 0 si inconnue.
     */
    fun tier(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return ChannelNameParser.Q_NONE
        return when {
            height >= 4000 || width >= 7000 -> ChannelNameParser.Q_8K
            height >= 2000 || width >= 3200 -> ChannelNameParser.Q_4K
            height >= 1000 || width >= 1800 -> ChannelNameParser.Q_FHD
            height >= 700 || width >= 1200 -> ChannelNameParser.Q_HD
            else -> ChannelNameParser.Q_SD
        }
    }

    /** « 1920×1080 » (ou « 1920x1080 ») → niveau ; 0 si illisible. */
    fun tierOf(resolution: String?): Int {
        val parts = resolution?.split('×', 'x', 'X')?.mapNotNull { it.trim().toIntOrNull() } ?: return ChannelNameParser.Q_NONE
        if (parts.size != 2) return ChannelNameParser.Q_NONE
        return tier(parts[0], parts[1])
    }

    /** Cadence arrondie à l'entier (23,976 → 24, 29,97 → 30, 59,94 → 60) ; null si inconnue ou aberrante. */
    fun roundFps(fps: Float?): Int? {
        if (fps == null || !fps.isFinite() || fps <= 0f) return null
        val r = fps.roundToInt()
        return r.takeIf { it in 1..FPS_MAX }
    }

    fun pack(tier: Int, fps: Int?): Int = tier.coerceIn(0, 9) * 1000 + (fps ?: 0).coerceIn(0, 999)
    fun tierOfPacked(packed: Int?): Int = (packed ?: 0) / 1000
    fun fpsOfPacked(packed: Int?): Int? = ((packed ?: 0) % 1000).takeIf { it > 0 }

    /** Mesure (niveau + cadence) d'une ligne de statistiques du moteur ; null si la résolution est inconnue. */
    fun measure(resolution: String?, frameRate: Float?): Int? {
        val t = tierOf(resolution)
        if (t == ChannelNameParser.Q_NONE) return null
        return pack(t, roundFps(frameRate))
    }

    /** Niveau affiché : la mesure gagne dès qu'elle existe, sinon celui du nom. */
    fun effectiveTier(nameTier: Int, packed: Int?): Int = tierOfPacked(packed).takeIf { it > 0 } ?: nameTier

    /** Libellé court d'un niveau ; null si inconnu. */
    fun label(tier: Int): String? = when (tier) {
        ChannelNameParser.Q_8K -> "8K"
        ChannelNameParser.Q_4K -> "4K"
        ChannelNameParser.Q_FHD -> "FHD"
        ChannelNameParser.Q_HD -> "HD"
        ChannelNameParser.Q_SD -> "SD"
        else -> null
    }

    /** Pastille du lecteur : « FHD · 50 fps » (mesure), « FHD » (mesure sans cadence ou nom seul) ; null si rien. */
    fun osdLabel(nameTier: Int, packed: Int?): String? {
        val base = label(effectiveTier(nameTier, packed)) ?: return null
        val fps = fpsOfPacked(packed)?.takeIf { tierOfPacked(packed) > 0 } ?: return base
        return "$base · $fps fps"
    }
}
