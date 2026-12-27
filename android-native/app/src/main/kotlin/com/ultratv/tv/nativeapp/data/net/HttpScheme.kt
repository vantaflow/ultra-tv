package com.ultratv.tv.nativeapp.data.net

private val HOST_LIKE = Regex("""^(?:[^\s/?#:@]+\.[^\s/?#:@]+|localhost)(?::\d{1,5})?(?:[/?#].*)?$""", RegexOption.IGNORE_CASE)

/**
 * Adresse saisie sans `http://` (« serveur.tld:8080 », « 192.168.1.10/liste.m3u ») : complétée, comme sur le bureau (#353).
 * Toute autre saisie est rendue telle quelle (espaces retirés), et le formulaire la signale si elle n'est pas valide.
 */
fun withHttpScheme(raw: String): String {
    val t = raw.trim()
    return if ("://" !in t && HOST_LIKE.matches(t)) "http://$t" else t
}
