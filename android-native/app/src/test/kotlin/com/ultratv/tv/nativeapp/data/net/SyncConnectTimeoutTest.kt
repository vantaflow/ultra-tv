package com.ultratv.tv.nativeapp.data.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncConnectTimeoutTest {
    @Test fun parDefaut_rienNeChange() = assertNull(SyncConnectTimeout().override(10_000))

    @Test fun reseauLent_allongeLeClientLong() {
        val t = SyncConnectTimeout().apply { valueMs = 20_000 }
        assertEquals(20_000, t.override(10_000))
    }

    @Test fun jamaisRaccourci() {
        val t = SyncConnectTimeout().apply { valueMs = 5_000 }
        assertNull(t.override(10_000))
    }

    @Test fun clientCourtDuLecteur_inchange() {
        val t = SyncConnectTimeout().apply { valueMs = 20_000 }
        assertNull(t.override(5_000))
    }
}
