package com.ultratv.tv.nativeapp.ui.components

import com.ultratv.tv.nativeapp.nav.Routes
import com.ultratv.tv.nativeapp.ui.mobile.liveCategoriesOnSide
import com.ultratv.tv.nativeapp.ui.mobile.livePreviewShown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #347 : rubriques masquées du menu latéral et catégories du Direct en colonne. */
class MenuVisibilityTest {
    @Test fun menuCompletParDefaut() {
        assertEquals(emptySet<String>(), hiddenMenuRoutes(""))
        assertEquals(railItemsFor(sport = true, replay = true), railItemsFor(sport = true, replay = true, hidden = emptySet()))
    }

    @Test fun accueilEtReglagesNeSeMasquentJamais() {
        assertEquals(setOf(Routes.GUIDE), hiddenMenuRoutes("home, guide,settings,account,inconnu"))
        assertEquals(emptySet<String>(), toggleMenuRoute(emptySet(), Routes.SETTINGS))
        val left = railItemsFor(sport = false, hidden = HIDEABLE_MENU_ROUTES.toSet()).map { it.route }
        assertEquals(listOf("home", "account", "settings"), left)
    }

    @Test fun afficherOuMasquerUneRubrique() {
        val h = toggleMenuRoute(emptySet(), Routes.GUIDE)
        assertFalse(railItemsFor(sport = true, hidden = h).any { it.route == Routes.GUIDE })
        assertTrue("le Sport, placé après le Guide, reste", railItemsFor(sport = true, hidden = h).any { it.route == Routes.SPORT })
        assertEquals(emptySet<String>(), toggleMenuRoute(h, Routes.GUIDE))
    }

    @Test fun categoriesEnColonneSurTabletteSeulement() {
        assertFalse(liveCategoriesOnSide(setting = true, widthDp = 390f))
        assertTrue(liveCategoriesOnSide(setting = true, widthDp = 800f))
        assertFalse(liveCategoriesOnSide(setting = false, widthDp = 1280f))
        assertTrue(livePreviewShown(900f, sideCategories = false))
        assertFalse(livePreviewShown(900f, sideCategories = true))
        assertTrue(livePreviewShown(1280f, sideCategories = true))
    }
}
