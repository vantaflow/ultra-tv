package com.ultratv.tv.nativeapp.ui.player.engine

import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #297 : chaîne RAI par relinker (URL .htm redirigée vers un .m3u8) affichée « format non pris en charge ». */
class HlsRetryTest {
    private val unsupported = PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED

    @Test fun conteneurInconnuSansType_reessaieEnHls() = assertTrue(HlsRetry.shouldRetry(unsupported, null, false))
    @Test fun unSeulEssai() = assertFalse(HlsRetry.shouldRetry(unsupported, null, true))
    @Test fun typeDejaImpose_pasDeNouvelEssai() = assertFalse(HlsRetry.shouldRetry(unsupported, MimeTypes.APPLICATION_M3U8, false))
    @Test fun autreErreur_pasDeNouvelEssai() =
        assertFalse(HlsRetry.shouldRetry(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, null, false))
}
