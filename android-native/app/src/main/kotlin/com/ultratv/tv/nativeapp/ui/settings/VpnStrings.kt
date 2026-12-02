package com.ultratv.tv.nativeapp.ui.settings

import com.ultratv.tv.nativeapp.R
import com.ultratv.tv.nativeapp.data.net.vpn.VpnError
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n

/** Libellés du VPN WireGuard (FR · EN · ES · AR), dans un fichier dédié comme [DnsStrings]. */
class VpnStrings(private val lang: AppLang) {
    private fun tx(id: Int, vararg args: Any): String = I18n.string(lang, id, *args)

    val group get() = tx(R.string.vpn_group)
    val toggle get() = tx(R.string.vpn_toggle)
    val off get() = tx(R.string.vpn_off)
    val connecting get() = tx(R.string.vpn_connecting)
    fun connected(endpoint: String) = tx(R.string.vpn_connected, endpoint)
    val config get() = tx(R.string.vpn_config)
    val none get() = tx(R.string.vpn_none)
    fun peers(n: Int) = tx(R.string.vpn_peers, n)
    val importPhone get() = tx(R.string.vpn_import_phone)
    val importFile get() = tx(R.string.vpn_import_file)
    val paste get() = tx(R.string.vpn_paste)
    val pasteSub get() = tx(R.string.vpn_paste_sub)
    val name get() = tx(R.string.vpn_name)
    val delete get() = tx(R.string.vpn_delete)
    val deleteConfirm get() = tx(R.string.vpn_delete_confirm)
    val deleteYes get() = tx(R.string.vpn_delete_yes)
    val scopeNote get() = tx(R.string.vpn_scope_note)
    val received get() = tx(R.string.vpn_received)
    val invalidConfig get() = tx(R.string.vpn_invalid)
    val noFileApp get() = tx(R.string.vpn_no_file_app)
    val fileUnreadable get() = tx(R.string.vpn_file_unreadable)
    val offerTitle get() = tx(R.string.vpn_offer_title)
    val offerYes get() = tx(R.string.vpn_offer_yes)
    val offerNo get() = tx(R.string.vpn_offer_no)

    fun error(e: VpnError): String = when (e) {
        VpnError.NO_CONFIG -> tx(R.string.vpn_err_no_config)
        VpnError.INVALID_CONFIG -> tx(R.string.vpn_invalid)
        VpnError.NOT_SUPPORTED -> tx(R.string.vpn_err_not_supported)
        VpnError.OTHER_VPN -> tx(R.string.vpn_err_other_vpn)
        VpnError.NO_HANDSHAKE -> tx(R.string.vpn_err_no_handshake)
        VpnError.DENIED -> tx(R.string.vpn_err_denied)
        VpnError.NOT_AUTHORIZED -> tx(R.string.vpn_err_not_authorized)
        VpnError.DNS_FAILURE -> tx(R.string.vpn_err_dns)
        VpnError.START_FAILED -> tx(R.string.vpn_err_start)
    }
}
