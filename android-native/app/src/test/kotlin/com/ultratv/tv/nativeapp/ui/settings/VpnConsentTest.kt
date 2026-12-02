package com.ultratv.tv.nativeapp.ui.settings

import com.ultratv.tv.nativeapp.data.net.vpn.VpnError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnConsentTest {
    @Test fun fenetreRefermeeAussitot_nonPrisEnCharge() {
        assertEquals(VpnError.NOT_SUPPORTED, VpnConsent.errorFor(closedInstantly = true))
    }

    @Test fun autreVpnPermanent_annonce() {
        assertEquals(VpnError.OTHER_VPN, VpnConsent.errorFor(closedInstantly = true, otherVpn = true))
        assertEquals(VpnError.DENIED, VpnConsent.errorFor(closedInstantly = false, otherVpn = true))
    }

    @Test fun vpnPermanentDUneAutreAppli_memeDeconnecte() {
        assertTrue(VpnConsent.otherVpn(vpnActive = false, alwaysOnPackage = "com.tailscale.ipn", ownPackage = "com.ultratv.tv.nativeapp"))
        assertTrue(VpnConsent.otherVpn(vpnActive = true, alwaysOnPackage = null, ownPackage = "com.ultratv.tv.nativeapp"))
        assertEquals(false, VpnConsent.otherVpn(vpnActive = false, alwaysOnPackage = "com.ultratv.tv.nativeapp", ownPackage = "com.ultratv.tv.nativeapp"))
        assertEquals(false, VpnConsent.otherVpn(vpnActive = false, alwaysOnPackage = null, ownPackage = "com.ultratv.tv.nativeapp"))
    }

    @Test fun refusApresAffichage_refus() {
        assertEquals(VpnError.DENIED, VpnConsent.errorFor(closedInstantly = false))
    }

    @Test fun pageVideAndroidTv_pasUnSelecteur() {
        assertTrue("com.android.tv.frameworkpackagestubs" in DOCUMENT_PICKER_STUBS)
    }
}
