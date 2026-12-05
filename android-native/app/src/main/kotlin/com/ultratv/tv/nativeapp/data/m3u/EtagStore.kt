package com.ultratv.tv.nativeapp.data.m3u

import javax.inject.Inject
import javax.inject.Singleton

/** Résultat d'un téléchargement de playlist avec reprise conditionnelle. [result] est null sur 304. */
data class M3uFetch(val result: M3uResult?, val etag: String, val lastModified: String)

/**
 * ETag / Last-Modified par URL de playlist, pour la reprise HTTP conditionnelle
 * (If-None-Match / If-Modified-Since) : un serveur qui répond 304 permet de
 * sauter téléchargement, analyse et écriture. Sans ETag côté serveur, le
 * comportement est identique à l'ancien chemin.
 */
@Singleton
class EtagStore @Inject constructor() {
    private val prefs = java.util.prefs.Preferences.userNodeForPackage(EtagStore::class.java)

    fun get(url: String): Pair<String, String>? {
        val etag = prefs.get(key(url, "etag"), null) ?: return null
        return etag to prefs.get(key(url, "lm"), "")
    }

    fun put(url: String, etag: String?, lastModified: String?) {
        if (etag.isNullOrEmpty() && lastModified.isNullOrEmpty()) return
        etag?.takeIf { it.isNotEmpty() }?.let { prefs.put(key(url, "etag"), it) }
        lastModified?.takeIf { it.isNotEmpty() }?.let { prefs.put(key(url, "lm"), it) }
    }

    private fun key(url: String, suffix: String) = "\"$url:$suffix\"".take(380)
}
