package com.ultratv.tv.nativeapp.ui.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.ultratv.tv.nativeapp.ui.common.LocalOverlayHost
import com.ultratv.tv.nativeapp.ui.common.OverlayHost
import com.ultratv.tv.nativeapp.ui.common.OverlayLayer
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Direct › appui long › « Autres qualités » quand la qualité est inconnue (« — ») et que le fournisseur envoie deux
 * variantes de même nom : libellés « — · M6 » répétés (télémétrie 1.3.72, Freebox Player POP). Depuis #347 les flux
 * identiques sont numérotés (« — #2 ») ; la boîte de choix doit de toute façon afficher un libellé répété sans planter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi")
class VariantPickerUnknownQualityTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun `deux variantes de qualite inconnue et de meme nom - pas de plantage, deux options`() {
        // Libellés identiques imposés : la boîte de choix ne s'en sert jamais comme clé brute.
        val labels = listOf("— · M6", "— · M6", "HD · M6")
        rule.setContent {
            val overlays = remember { OverlayHost() }
            CompositionLocalProvider(LocalOverlayHost provides overlays) {
                Box(Modifier.fillMaxSize()) {
                    ChoiceDialog("Autres qualités", labels.mapIndexed { i, l -> i.toLong() to l }, 0L, {}, {})
                    OverlayLayer(overlays)
                }
            }
        }
        rule.waitForIdle()
        assertEquals(2, rule.onAllNodesWithText("— · M6").fetchSemanticsNodes().size)
        assertEquals(1, rule.onAllNodesWithText("HD · M6").fetchSemanticsNodes().size)
    }

    @Test fun `flux identiques numerotes, mentions techniques affichees`() {
        fun ch(id: Long, name: String) = com.ultratv.tv.nativeapp.data.db.ChannelEntity(id = id, providerId = 1, remoteId = "$id", name = name, logo = null, streamUrl = "u$id", num = id.toInt(), categoryId = "c", epgChannelId = null)
        assertEquals(listOf("—", "— #2", "RAW", "FHD · HEVC"), variantChoiceLabels(listOf(ch(1, "M6"), ch(2, "M6"), ch(3, "M6 RAW"), ch(4, "M6 FHD HEVC"))))
    }
}
