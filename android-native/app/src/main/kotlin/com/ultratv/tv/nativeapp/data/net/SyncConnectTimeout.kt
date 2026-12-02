package com.ultratv.tv.nativeapp.data.net

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Délai de connexion des catalogues (Xtream, Stalker) réglé par l'adaptation au réseau (`AutoSettings.connectTimeoutMs`) :
 * [valueMs] est lu à chaque requête, mis à jour au début de chaque synchro. Il ne fait qu'ALLONGER le délai du client (jamais
 * sous [floorMs], le délai historique de 10 s) et seulement pour les requêtes du client au délai long : les petits appels du
 * lecteur (client à 5 s) gardent leur délai court, pour que « Chargement » ne s'éternise pas sur un portail muet.
 */
class SyncConnectTimeout(private val floorMs: Int = FLOOR_MS) : Interceptor {
    @Volatile var valueMs: Int = floorMs

    /** Délai à appliquer à une requête dont le délai actuel est [currentMs] ; null = inchangé. */
    fun override(currentMs: Int): Int? {
        val want = maxOf(floorMs, valueMs)
        return if (currentMs >= floorMs && want > currentMs) want else null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val ms = override(chain.connectTimeoutMillis()) ?: return chain.proceed(chain.request())
        return chain.withConnectTimeout(ms, TimeUnit.MILLISECONDS).proceed(chain.request())
    }

    companion object {
        const val FLOOR_MS = 10_000
    }
}
