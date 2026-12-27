package com.ultratv.tv.nativeapp.data.net

import org.junit.Assert.assertEquals
import org.junit.Test

/** #353 : adresse saisie sans http:// acceptée comme sur le bureau. */
class HttpSchemeTest {
    @Test fun hoteSansSchema_complete() {
        assertEquals("http://192.0.2.10:8080", withHttpScheme(" 192.0.2.10:8080 "))
        assertEquals("http://serveur.invalid/liste.m3u", withHttpScheme("serveur.invalid/liste.m3u"))
    }

    @Test fun adresseComplete_inchangee() {
        assertEquals("https://serveur.invalid", withHttpScheme("https://serveur.invalid"))
        assertEquals("http://serveur.invalid:80/c/", withHttpScheme("http://serveur.invalid:80/c/"))
    }

    @Test fun saisieInvalide_jamaisCompletee() {
        for (s in listOf("", "pas-une-url", "deux mots.tld", "ftp://serveur.invalid", "http:/serveur.invalid")) assertEquals(s, withHttpScheme(s))
    }
}
