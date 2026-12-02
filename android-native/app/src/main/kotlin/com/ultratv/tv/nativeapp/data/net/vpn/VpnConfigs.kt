package com.ultratv.tv.nativeapp.data.net.vpn

import com.wireguard.android.backend.BackendException
import com.wireguard.config.Config
import com.wireguard.config.Interface

/**
 * Règles pures du VPN WireGuard de l'appli (testées sans Android) : lecture d'une configuration `.conf` fournie par
 * l'utilisateur, résumé affichable (jamais la clé privée) et restriction du tunnel à l'appli seule.
 */
object VpnConfigs {
    /** Taille maximale d'une configuration (même plafond que la page /envoyer du Worker). */
    const val MAX_LENGTH = 6000

    enum class Invalid { EMPTY, TOO_LONG, SYNTAX, NO_PEER, NO_ENDPOINT }

    /** Ce que l'on peut montrer d'une configuration : serveur et nombre de pairs, jamais les clés. */
    data class Summary(val endpoint: String, val peers: Int, val fullTunnel: Boolean)

    sealed interface Parsed {
        data class Ok(val config: Config, val summary: Summary) : Parsed {
            override fun toString() = "Ok(${summary.peers} peer(s))"
        }
        data class Error(val reason: Invalid) : Parsed
    }

    private val KEYS = listOf(
        "PrivateKey", "Address", "DNS", "MTU", "ListenPort", "IncludedApplications", "ExcludedApplications",
        "PublicKey", "PresharedKey", "AllowedIPs", "Endpoint", "PersistentKeepalive",
    )
    // Précédé d'un début de texte ou d'un espace : une clé en base64 peut finir par « DNS= » ou « MTU= ».
    private val LINE_START = Regex("""(?:^|\s+)(\[(?:Interface|Peer)]|(?:${KEYS.joinToString("|")})\s*=)""", RegexOption.IGNORE_CASE)


    /**
     * Texte d'une configuration remis en lignes : fins de ligne Windows ramenées à \n, et chaque section ou clé connue
     * replacée en début de ligne (un champ de saisie sur une ligne, à la télécommande ou par collage, remplace les retours
     * à la ligne par des espaces).
     */
    fun normalize(text: String?): String {
        val t = text?.replace("\r\n", "\n")?.replace('\r', '\n')?.trim().orEmpty()
        if (t.length > MAX_LENGTH) return t
        return LINE_START.replace(t) { "\n" + it.groupValues[1] }.lines().joinToString("\n") { it.trim() }.trim()
    }

    /** Configuration WireGuard texte → [Parsed]. Fins de ligne Windows acceptées ; au moins un pair avec Endpoint. */
    fun parse(text: String?): Parsed {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty()) return Parsed.Error(Invalid.EMPTY)
        if (raw.length > MAX_LENGTH) return Parsed.Error(Invalid.TOO_LONG)
        val t = normalize(raw)
        val config = runCatching { Config.parse(t.byteInputStream(Charsets.UTF_8)) }.getOrNull() ?: return Parsed.Error(Invalid.SYNTAX)
        if (config.peers.isEmpty()) return Parsed.Error(Invalid.NO_PEER)
        val endpoint = config.peers.firstNotNullOfOrNull { p -> p.endpoint.orElse(null) } ?: return Parsed.Error(Invalid.NO_ENDPOINT)
        val full = config.peers.any { p -> p.allowedIps.any { it.mask == 0 } }
        return Parsed.Ok(config, Summary(endpointLabel(endpoint.host, endpoint.port), config.peers.size, full))
    }

    /** « vpn.exemple.com:51820 », IPv6 entre crochets. */
    fun endpointLabel(host: String, port: Int): String = (if (host.contains(':')) "[$host]" else host) + ":" + port

    /**
     * Même configuration, restreinte à l'appli [packageName] : seul le trafic d'Ultra TV passe par le tunnel, le reste de
     * l'appareil n'est pas touché. Les IncludedApplications / ExcludedApplications de la configuration sont ignorées.
     */
    fun forApp(config: Config, packageName: String): Config {
        val i = config.`interface`
        val b = Interface.Builder()
            .addAddresses(i.addresses)
            .addDnsServers(i.dnsServers)
            .addDnsSearchDomains(i.dnsSearchDomains)
            .setKeyPair(i.keyPair)
            .includeApplication(packageName)
        i.listenPort.ifPresent { b.setListenPort(it) }
        i.mtu.ifPresent { b.setMtu(it) }
        return Config.Builder().setInterface(b.build()).addPeers(config.peers).build()
    }

    /** Cause d'échec d'un démarrage du tunnel, sans détail sensible (journalisable). */
    fun classify(t: Throwable): VpnError = when ((t as? BackendException)?.reason) {
        // Interface du tunnel refusée par le système : autorisation VPN absente ou retirée depuis.
        BackendException.Reason.VPN_NOT_AUTHORIZED, BackendException.Reason.TUN_CREATION_ERROR -> VpnError.NOT_AUTHORIZED
        BackendException.Reason.DNS_RESOLUTION_FAILURE -> VpnError.DNS_FAILURE
        else -> VpnError.START_FAILED
    }
}

/** Causes d'erreur affichées (et seules journalisées : jamais la configuration ni le serveur). */
enum class VpnError { NO_CONFIG, INVALID_CONFIG, NOT_SUPPORTED, OTHER_VPN, NO_HANDSHAKE, DENIED, NOT_AUTHORIZED, DNS_FAILURE, START_FAILED }

/** État du VPN de l'appli. */
sealed interface VpnState {
    data object Off : VpnState
    data object Connecting : VpnState
    data class Connected(val endpoint: String) : VpnState
    data class Error(val error: VpnError) : VpnState
}
