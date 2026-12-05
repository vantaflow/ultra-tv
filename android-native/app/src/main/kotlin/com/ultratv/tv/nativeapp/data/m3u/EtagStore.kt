package com.ultratv.tv.nativeapp.data.m3u

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Résultat d'un téléchargement de playlist avec reprise conditionnelle. [result] est null sur 304. */
data class M3uFetch(val result: M3uResult?, val etag: String, val lastModified: String)

/**
 * Validateurs HTTP (ETag / Last-Modified) de la dernière playlist ÉCRITE, par source, avec la clé des réglages qui ont
 * filtré cette écriture ([filterKey] : catégories actives, langues, chaînes masquées, code parental). Un 304 ne saute
 * l'écriture que si ces réglages n'ont pas changé depuis : une catégorie réactivée doit retrouver ses chaînes même si
 * la playlist, elle, n'a pas bougé. Sans validateur côté serveur, rien ne change.
 * En mémoire par défaut (tests) ; [Persistent] pour l'appli.
 */
open class EtagStore {
    data class Entry(val etag: String, val lastModified: String, val filterKey: String)

    private val mem = HashMap<String, Entry>()
    open fun get(key: String): Entry? = synchronized(mem) { mem[key] }
    open fun put(key: String, e: Entry) { synchronized(mem) { mem[key] = e } }
    open fun clear(key: String) { synchronized(mem) { mem.remove(key) } }

    @Singleton
    class Persistent @Inject constructor(@ApplicationContext ctx: Context) : EtagStore() {
        private val sp = ctx.getSharedPreferences("m3u_etag", Context.MODE_PRIVATE)
        override fun get(key: String): Entry? {
            val e = sp.getString("$key|e", null) ?: return null
            return Entry(e, sp.getString("$key|m", "").orEmpty(), sp.getString("$key|f", "").orEmpty())
        }
        override fun put(key: String, e: Entry) { sp.edit().putString("$key|e", e.etag).putString("$key|m", e.lastModified).putString("$key|f", e.filterKey).apply() }
        override fun clear(key: String) { sp.edit().remove("$key|e").remove("$key|m").remove("$key|f").apply() }
    }

    companion object {
        /** Clé d'une source : identifiant + adresse (une adresse modifiée repart sans validateur). */
        fun key(providerId: Long, url: String) = "$providerId|${url.hashCode()}"
    }
}
