package com.ultratv.tv.nativeapp.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Clé de regroupement des copies d'un titre : prefixes fournisseur, qualité / langue, année, article. */
class TitleGroupTest {
    private fun key(name: String, year: Int? = null) = TitleGroup.keyOf(name, year, false)

    @Test fun prefixeFournisseurAmz_fusionneAvecLeTitreSeul() =
        assertEquals(key("MELANIA the Series"), key("AMZ: MELANIA the Series"))

    @Test fun prefixeNetflixEtCodeCourt() {
        assertEquals(key("Stranger Things"), key("NF: Stranger Things"))
        assertEquals(key("Stranger Things"), key("NETFLIX: Stranger Things"))
        assertEquals(key("Severance"), key("ATVP: Severance"))
    }

    @Test fun prefixeEnMajusculesLongNEstPasRetire() =
        // « Alien: Romulus » (casse mixte) et « ALIEN: ROMULUS » ne perdent pas leur premier mot.
        assertNotEquals(key("Romulus"), key("ALIEN: Romulus"))

    @Test fun nocturne4KEtHD_memeGroupe() {
        assertEquals(key("Nocturne", 2021), key("Nocturne 4K", 2021))
        assertEquals(key("Nocturne 4K", 2021), key("Nocturne HD", 2021))
        assertEquals(key("Nocturne", 2021), key("4K-NF - Nocturne (2021)"))
    }

    @Test fun mentionsDeLangueEnQueueOuEnTete_ignorees() {
        assertEquals(key("Avatar", 2009), key("Avatar VOSTFR", 2009))
        assertEquals(key("Avatar", 2009), key("Avatar MULTI", 2009))
        assertEquals(key("Avatar", 2009), key("Avatar FRENCH", 2009))
        assertEquals(key("Avatar", 2009), key("FR - Avatar VF", 2009))
        assertEquals(key("Avatar", 2009), key("VF Avatar", 2009))
    }

    @Test fun titreTraduitNeFusionnePas() =
        assertNotEquals(key("Where's Wanda?", 2021), key("Où est Wanda?", 2021))

    @Test fun homonymesDAnneesDifferentes_nonFusionnes() {
        assertNotEquals(key("Dune", 1984), key("Dune", 2021))
        assertNotEquals(key("Dune (1984)"), key("Dune (2021)"))
    }

    @Test fun anneeDuNomUtiliseeSiChampAbsent_etChampPrioritaire() {
        assertEquals(key("Dune", 2021), key("Dune (2021)"))
        assertEquals(key("Dune", 2021), key("Dune (1984)", 2021))   // le champ du fournisseur l'emporte
    }

    @Test fun anneeAbsente_formeSonPropreGroupe_regleDocumentee() {
        assertTrue(key("Nocturne").endsWith("|0"))
        assertNotEquals(key("Nocturne"), key("Nocturne", 2021))
    }

    @Test fun articleInitialRetire_commeLaClePourLeTri() {
        assertEquals(key("The Office", 2005), key("Office", 2005))
        assertEquals(key("Les Nuits Courtes", 2020), key("Nuits Courtes", 2020))
    }

    @Test fun accentsCasseEtPonctuationIgnores() =
        assertEquals(key("Amélie", 2001), key("AMELIE!", 2001))

    @Test fun clePasVide_etTitreSeulDeTagConserve() {
        assertEquals("hd|0", key("HD"))
        assertTrue(key("").isNotEmpty())
    }

    @Test fun lamemeCleQueLaRechercheDedupliquee() =
        assertEquals(SearchDedup.key("AMZ: Foo Bar", 2020), key("Foo Bar", 2020))

    /**
     * Un titre à deux-points de plus de 4 lettres n'est pas pris pour un code de plateforme (« ALIEN: » reste dans la clé).
     * Limite assumée : un code de 1 à 4 lettres en majuscules (« TRON: Legacy ») se lit comme un préfixe de fournisseur.
     */
    @Test fun titreADeuxPointsLong_gardeSonPremierMot() {
        assertEquals(key("Alien Romulus", 2024), key("ALIEN: Romulus", 2024))
        assertNotEquals(key("Romulus", 2024), key("ALIEN: Romulus", 2024))
    }

    @Test fun anneeApresTiretEtCrochets_lues() {
        // Fournisseur qui écrit « Titre - 2026 [MULTI-SUB] » : même groupe que « Titre (2026) ».
        assertEquals(key("Learning You (2026)"), key("Learning You - 2026 [MULTI-SUB]"))
        assertEquals("learning you|2026", key("Learning You - 2026 [MULTI-SUB]"))
        assertEquals(key("Gabriella", 2026), key("Gabriella - 2026 [MULTI-SUB]"))
        // Sans année : son propre groupe (« |0 »), réuni dans les rangées par BestCopies.
        assertEquals("gabriella|0", key("Gabriella -"))
    }

    @Test fun anneeSansTiret_resteDansLeTitre() {
        assertNotEquals(key("Blade Runner", 2049), key("Blade Runner 2049"))
        assertEquals("1917" to null, TitleGroup.stripSuffixes("1917"))
        assertEquals("Blade Runner 2049" to null, TitleGroup.stripSuffixes("Blade Runner 2049"))
        assertTrue(key("[REC]").isNotBlank())
    }
}
