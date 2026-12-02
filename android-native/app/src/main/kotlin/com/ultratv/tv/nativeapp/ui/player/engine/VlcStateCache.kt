package com.ultratv.tv.nativeapp.ui.player.engine

/**
 * État du lecteur LibVLC tel que l'interface le lit : position, durée, lecture en cours, pistes, statistiques. Chaque
 * lecture directe (`MediaPlayer.time`, `length`, `videoTracksCount`, `audioTracks`…) est un appel natif qui prend le
 * verrou du lecteur et peut attendre plusieurs secondes le fil de sortie vidéo : appelés depuis le fil principal (boucles
 * du lecteur, MediaSession), ils provoquaient des ANR (getLength, getVideoTracksCount). Ici les valeurs viennent des
 * événements de LibVLC (temps, durée, lecture) ou d'un rafraîchissement sur le fil du moteur (pistes, statistiques).
 */
internal class VlcStateCache {
    /** Pistes d'un type : (identifiant LibVLC, nom) dans l'ordre de LibVLC, et l'identifiant choisi (-1 : aucune). */
    data class Tracks(val list: List<Pair<Int, String>> = emptyList(), val selected: Int = -1)

    @Volatile var timeMs: Long = 0L
        private set
    @Volatile var lengthMs: Long = -1L
        private set
    @Volatile var playing: Boolean = false
        private set
    @Volatile var videoTracks: Int = 0
    @Volatile var audio: Tracks = Tracks()
    @Volatile var text: Tracks = Tracks()
    @Volatile var stats: EngineStats = EngineStats()

    /** Nouveau média : rien de l'ancien ne doit rester affiché (barre, pistes, « audio seul »). */
    fun onLoad() {
        timeMs = 0L; lengthMs = -1L; playing = false
        videoTracks = 0; audio = Tracks(); text = Tracks(); stats = EngineStats()
    }

    fun onTime(ms: Long) { timeMs = ms.coerceAtLeast(0L) }

    /** Durée inconnue (direct, ou pas encore lue) : -1, comme avant. */
    fun onLength(ms: Long) { lengthMs = if (ms > 0) ms else -1L }

    fun onPlaying(isPlaying: Boolean) { playing = isPlaying }

    /** Déplacement demandé : la barre va tout de suite à la cible (l'événement de temps suit). */
    fun onSeek(ms: Long) { timeMs = ms.coerceAtLeast(0L) }

    /** Une image affichée prouve qu'il y a une piste vidéo, même avant le rafraîchissement des pistes. */
    fun onVout(count: Int) { if (count > 0 && videoTracks == 0) videoTracks = 1 }
}
