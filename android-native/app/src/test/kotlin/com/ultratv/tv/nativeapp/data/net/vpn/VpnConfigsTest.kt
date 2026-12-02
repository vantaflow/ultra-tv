package com.ultratv.tv.nativeapp.data.net.vpn

import com.ultratv.tv.nativeapp.data.config.WebSendLogic
import com.wireguard.android.backend.BackendException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lecture des configurations WireGuard, restriction à l'appli et réception depuis le téléphone (clés de test aléatoires). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VpnConfigsTest {
    private val conf = """
        [Interface]
        PrivateKey = Co2GyjEWl6qHqYBV6kg3yTHuSDhJm1YifiE2bEJgCE0=
        Address = 10.8.0.2/32
        DNS = 1.1.1.1
        IncludedApplications = com.autre.appli

        [Peer]
        PublicKey = 9CxBwXZ99olHcGpQSpTKKeBGWVXi9eNmFSxwpzBQR9o=
        AllowedIPs = 0.0.0.0/0, ::/0
        Endpoint = vpn.exemple.test:51820
    """.trimIndent()

    private fun ok(text: String) = VpnConfigs.parse(text) as VpnConfigs.Parsed.Ok

    @Test fun configurationValide_resumeSansCle() {
        val p = ok(conf)
        assertEquals(VpnConfigs.Summary("vpn.exemple.test:51820", 1, true), p.summary)
        assertFalse(p.toString().contains("Co2Gyj"))
    }

    @Test fun finsDeLigneWindows_etTexteSurUneLigne() {
        ok(conf.replace("\n", "\r\n"))
        // Champ de saisie sur une ligne : retours à la ligne remplacés par des espaces.
        val oneLine = conf.lines().joinToString(" ")
        assertEquals(VpnConfigs.Summary("vpn.exemple.test:51820", 1, true), ok(oneLine).summary)
    }

    @Test fun cleQuiFinitParUnNomDeCle_pasCoupee() {
        // « …DNS= » en fin de clé : ce n'est pas un début de ligne.
        assertEquals(conf.lines().joinToString("\n") { it.trim() }.replace("\n\n", "\n"), VpnConfigs.normalize(conf))
        assertTrue(VpnConfigs.normalize("PrivateKey = abcDNS= Address = 1.2.3.4/32").contains("abcDNS="))
    }

    @Test fun configurationsInvalides() {
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.EMPTY), VpnConfigs.parse("  "))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.EMPTY), VpnConfigs.parse(null))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.TOO_LONG), VpnConfigs.parse(conf + "#".repeat(VpnConfigs.MAX_LENGTH)))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.SYNTAX), VpnConfigs.parse(conf.replace("Co2Gyj", "@@")))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.SYNTAX), VpnConfigs.parse("bonjour"))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.NO_PEER), VpnConfigs.parse(conf.substringBefore("[Peer]")))
        assertEquals(VpnConfigs.Parsed.Error(VpnConfigs.Invalid.NO_ENDPOINT), VpnConfigs.parse(conf.lines().filterNot { it.startsWith("Endpoint") }.joinToString("\n")))
    }

    @Test fun tunnelLimiteALAppli_appliIncluseRemplacee() {
        val forced = VpnConfigs.forApp(ok(conf).config, "com.ultratv.tv.nativeapp")
        assertEquals(setOf("com.ultratv.tv.nativeapp"), forced.`interface`.includedApplications)
        assertTrue(forced.`interface`.excludedApplications.isEmpty())
        // Le reste est conservé : adresses, DNS, clés, pairs.
        assertEquals(ok(conf).config.`interface`.addresses, forced.`interface`.addresses)
        assertEquals(ok(conf).config.`interface`.dnsServers, forced.`interface`.dnsServers)
        assertEquals(ok(conf).config.`interface`.keyPair.privateKey, forced.`interface`.keyPair.privateKey)
        assertEquals(ok(conf).config.peers, forced.peers)
    }

    @Test fun appliExclueDansLaConfiguration_ignoree() {
        val c = conf.replace("IncludedApplications = com.autre.appli", "ExcludedApplications = com.ultratv.tv.nativeapp")
        val forced = VpnConfigs.forApp(ok(c).config, "com.ultratv.tv.nativeapp")
        assertEquals(setOf("com.ultratv.tv.nativeapp"), forced.`interface`.includedApplications)
        assertTrue(forced.`interface`.excludedApplications.isEmpty())
    }

    @Test fun serveurIpv6_entreCrochets() {
        assertEquals("[2001:db8::1]:51820", VpnConfigs.endpointLabel("2001:db8::1", 51820))
        assertEquals("1.2.3.4:443", VpnConfigs.endpointLabel("1.2.3.4", 443))
    }

    @Test fun classementDesErreursDuMoteur() {
        assertEquals(VpnError.NOT_AUTHORIZED, VpnConfigs.classify(BackendException(BackendException.Reason.VPN_NOT_AUTHORIZED)))
        assertEquals(VpnError.NOT_AUTHORIZED, VpnConfigs.classify(BackendException(BackendException.Reason.TUN_CREATION_ERROR)))
        assertEquals(VpnError.DNS_FAILURE, VpnConfigs.classify(BackendException(BackendException.Reason.DNS_RESOLUTION_FAILURE)))
        assertEquals(VpnError.START_FAILED, VpnConfigs.classify(BackendException(BackendException.Reason.GO_ACTIVATION_ERROR_CODE, 3)))
        assertEquals(VpnError.START_FAILED, VpnConfigs.classify(IllegalStateException("x")))
    }

    @Test fun envoiDepuisLeTelephone_typeVpn() {
        val s = WebSendLogic.parseSource(JSONObject().put("kind", "vpn").put("name", "Mon VPN").put("config", conf))!!
        assertEquals("VPN", s.kind)
        assertEquals("Mon VPN", s.name)
        assertEquals(conf, s.config)
        assertEquals("WebSource(kind=VPN)", s.toString())
        assertNull(WebSendLogic.parseSource(JSONObject().put("kind", "VPN").put("config", "[Interface]")))
        assertNull(WebSendLogic.parseSource(JSONObject().put("kind", "VPN")))
    }
}
