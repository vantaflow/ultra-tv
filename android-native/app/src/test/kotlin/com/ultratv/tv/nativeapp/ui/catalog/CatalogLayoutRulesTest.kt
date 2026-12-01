package com.ultratv.tv.nativeapp.ui.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogLayoutRulesTest {
    @Test fun colonnes_autoEtExplicites() {
        assertEquals(7, CatalogLayoutRules.columns(0, split = true, touch = false, touchColumns = 3))
        assertEquals(7, CatalogLayoutRules.columns(0, split = false, touch = false, touchColumns = 3))
        assertEquals(4, CatalogLayoutRules.columns(4, split = true, touch = false, touchColumns = 3))
        assertEquals(6, CatalogLayoutRules.columns(6, split = false, touch = false, touchColumns = 3))
        // Tactile : toujours adaptatif, jamais le réglage TV.
        assertEquals(3, CatalogLayoutRules.columns(6, split = false, touch = true, touchColumns = 3))
        // Valeur invalide mémorisée : retombe sur l'automatique.
        assertEquals(7, CatalogLayoutRules.columns(9, split = true, touch = false, touchColumns = 3))
    }

    @Test fun rotationDesChoix_boucle() {
        assertEquals(4, CatalogLayoutRules.next(CatalogLayoutRules.COLUMN_CHOICES, 0))
        assertEquals(0, CatalogLayoutRules.next(CatalogLayoutRules.COLUMN_CHOICES, 6))
        assertEquals(CatalogFilter.Sort.RECENT, CatalogLayoutRules.next(CatalogFilter.Sort.entries, CatalogFilter.Sort.PROVIDER))
        assertEquals(CatalogFilter.Sort.TITLE, CatalogLayoutRules.next(CatalogFilter.Sort.entries, CatalogFilter.Sort.RATING))
        assertEquals(CatalogFilter.Sort.PROVIDER, CatalogLayoutRules.next(CatalogFilter.Sort.entries, CatalogFilter.Sort.TITLE))
        assertEquals(CatalogLayout.ROWS, CatalogLayoutRules.next(CatalogLayout.entries, CatalogLayout.SPLIT))
    }

    @Test fun autoSplit_pleineLargeur_commeLesRangees() {
        assertEquals(CatalogLayoutRules.AUTO_ROWS, CatalogLayoutRules.AUTO_SPLIT)
        assertEquals(7, CatalogLayoutRules.effectiveForLabel(0, split = true))
        // Choix explicites conservés.
        assertEquals(4, CatalogLayoutRules.effectiveForLabel(4, split = true))
        assertEquals(5, CatalogLayoutRules.effectiveForLabel(5, split = true))
        assertEquals(6, CatalogLayoutRules.effectiveForLabel(6, split = true))
    }

    @Test fun debordementDeLAfficheFocalisee() {
        // 200 de large, ×1,15 : 15 de chaque côté + contour ; 22,5 en hauteur (2:3) + contour.
        assertEquals(25f, CatalogLayoutRules.focusOverflowX(200f, 10f), 0.01f)
        assertEquals(32.5f, CatalogLayoutRules.focusOverflowY(200f, 10f), 0.01f)
    }

    @Test fun defilementAvecMarge() {
        // Visible avec sa marge : pas de défilement.
        assertEquals(0f, CatalogLayoutRules.scrollWithMargin(40f, 300f, 1000f, 30f), 0.01f)
        // Collée en haut : on remonte de la marge manquante.
        assertEquals(-30f, CatalogLayoutRules.scrollWithMargin(0f, 300f, 1000f, 30f), 0.01f)
        // Dépasse en bas : on descend jusqu'à laisser la marge sous l'affiche.
        assertEquals(130f, CatalogLayoutRules.scrollWithMargin(800f, 300f, 1000f, 30f), 0.01f)
        // Trop grande pour la zone : début aligné (marge comprise).
        assertEquals(170f, CatalogLayoutRules.scrollWithMargin(200f, 1000f, 1000f, 30f), 0.01f)
    }

    @Test fun premiereLigne_pourLeFocusVersLaBande() {
        assertTrue(CatalogLayoutRules.isFirstRow(0, 7))
        assertTrue(CatalogLayoutRules.isFirstRow(6, 7))
        assertTrue(!CatalogLayoutRules.isFirstRow(7, 7))
        assertTrue(!CatalogLayoutRules.isFirstRow(0, 0))
    }

    @Test fun preferences_valeursInconnuesRetombentSurLesDefauts() {
        assertEquals(CategorySource.PROVIDER, CategorySource.parse(null))
        assertEquals(CategorySource.PROVIDER, CategorySource.parse("provider"))
        assertEquals(CatalogLayout.SPLIT, CatalogLayout.parse("zzz"))
        assertEquals(CatalogLayout.ROWS, CatalogLayout.parse("rows"))
    }

    @Test fun triExistants_codesStables() {
        assertEquals(listOf(0, 1, 2, 3), CatalogFilter.Sort.entries.map { it.code })
        assertTrue(CatalogFilter(sort = CatalogFilter.Sort.TITLE).narrows)
        assertTrue(!CatalogFilter.DEFAULT.narrows)
        assertTrue(CatalogFilter(sort = CatalogFilter.Sort.RATING).narrows)
    }
}
