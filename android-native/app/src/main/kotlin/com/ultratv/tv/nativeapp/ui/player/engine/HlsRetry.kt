package com.ultratv.tv.nativeapp.ui.player.engine

import androidx.media3.common.PlaybackException

/**
 * Lien sans extension qui redirige vers un manifeste HLS (p. ex. un « relinker » de chaîne publique) : Media3 devine
 * le type d'après l'URL d'origine, le lit comme un fichier simple et échoue sur un conteneur inconnu. Un seul nouvel
 * essai en HLS, seulement quand aucun type n'avait été imposé.
 */
object HlsRetry {
    fun shouldRetry(errorCode: Int, mimeType: String?, alreadyTried: Boolean): Boolean =
        !alreadyTried && mimeType == null && (
            errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
            )
}
