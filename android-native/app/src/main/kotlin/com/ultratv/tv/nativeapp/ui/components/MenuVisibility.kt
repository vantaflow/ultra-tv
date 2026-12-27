package com.ultratv.tv.nativeapp.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.ultratv.tv.nativeapp.nav.Routes

/**
 * Rubriques du menu latéral (TV et tablette) que l'utilisateur peut masquer (#347). Accueil, Compte et Réglages restent
 * toujours affichés : on peut toujours revenir en arrière. Sport garde son propre réglage. Masquer une rubrique ne retire
 * que son entrée du menu, l'écran reste accessible autrement (accueil, recherche).
 */
val HIDEABLE_MENU_ROUTES = listOf(Routes.LIVE, Routes.GUIDE, Routes.REPLAY, Routes.MOVIES, Routes.SERIES, Routes.FAVORITES, "recordings", Routes.DOWNLOADS)

/** Réglage enregistré (« guide,recordings ») → rubriques masquées ; valeurs inconnues ignorées. */
fun hiddenMenuRoutes(saved: String?): Set<String> =
    saved.orEmpty().split(',').map { it.trim() }.filter { it in HIDEABLE_MENU_ROUTES }.toSet()

/** Affiche ou masque [route] ; sans effet sur une rubrique qui doit rester. */
fun toggleMenuRoute(hidden: Set<String>, route: String): Set<String> = when (route) {
    !in HIDEABLE_MENU_ROUTES -> hidden
    in hidden -> hidden - route
    else -> hidden + route
}

/** Rubriques masquées du menu latéral ; vide = menu complet. */
val LocalHiddenMenu = staticCompositionLocalOf<Set<String>> { emptySet() }
