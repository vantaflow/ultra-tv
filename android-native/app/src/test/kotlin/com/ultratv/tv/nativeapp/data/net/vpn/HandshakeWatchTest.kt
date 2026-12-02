package com.ultratv.tv.nativeapp.data.net.vpn

import org.junit.Assert.assertEquals
import org.junit.Test

class HandshakeWatchTest {
    @Test fun reponseDuServeur_connecte() {
        assertEquals(HandshakeWatch.Result.CONNECTED, HandshakeWatch.decide(receivedBytes = 92, elapsedMs = 800))
        // Une réponse tardive compte encore, même au-delà du délai.
        assertEquals(HandshakeWatch.Result.CONNECTED, HandshakeWatch.decide(receivedBytes = 92, elapsedMs = 25_000))
    }

    @Test fun serveurMuet_attenteDelai() {
        assertEquals(HandshakeWatch.Result.WAITING, HandshakeWatch.decide(receivedBytes = 0, elapsedMs = 19_999))
        assertEquals(HandshakeWatch.Result.TIMED_OUT, HandshakeWatch.decide(receivedBytes = 0, elapsedMs = 20_000))
    }
}
