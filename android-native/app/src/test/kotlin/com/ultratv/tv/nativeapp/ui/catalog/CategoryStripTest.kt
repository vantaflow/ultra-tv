package com.ultratv.tv.nativeapp.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import com.ultratv.tv.nativeapp.ui.common.InputClock
import com.ultratv.tv.nativeapp.ui.design.Ux
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Bande de catégories en haut des écrans Films / Séries (TV, liste + grille) : rendue au-dessus de la grille, ◀ / ▶ la
 * parcourent (inversés en arabe), le focus d'une puce déclenche l'aperçu, ▼ passe à la grille.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi")
class CategoryStripTest {
    @get:Rule val rule = createComposeRule()

    private val chips = listOf(
        CategoryChip("action", "Action", 120), CategoryChip("comedie", "Comédie", 90), CategoryChip("familial", "Familial", 60),
        // Identifiant répété par le fournisseur : clés de LazyRow départagées, pas de plantage.
        CategoryChip("familial", "Familial bis", 5),
    )
    private val previews = mutableListOf<String>()
    private val downs = mutableListOf<String>()

    private fun mount(rtl: Boolean = false, selected: String? = "comedie") {
        I18n.init(ApplicationProvider.getApplicationContext())
        val lang = if (rtl) AppLang.Arabic else AppLang.French
        val selReq = FocusRequester()
        rule.setContent {
            CompositionLocalProvider(
                LocalDs provides designStringsFor(lang), LocalStrings provides stringsFor(lang),
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                val listReq = remember { FocusRequester() }
                val gridReq = remember { FocusRequester() }
                Column(Modifier.fillMaxSize().background(Ux.Bg)) {
                    CategoryStrip(
                        chips = chips, selected = selected, listState = rememberLazyListState(), listReq = listReq, selReq = selReq,
                        onListFocus = {}, onFocusChip = { previews += it },
                        onDown = { c -> downs += c.remoteId; gridReq.requestFocus(); true },
                        onClick = {},
                        modifier = Modifier.testTag("strip"),
                    )
                    Box(Modifier.fillMaxWidth().height(200.dp).testTag("grid").focusRequester(gridReq).focusable())
                }
            }
        }
        rule.waitForIdle()
        rule.runOnIdle { selReq.requestFocus() }
        rule.waitForIdle()
    }

    private fun press(key: Key, code: Int) {
        InputClock.lastKeyCode = code
        InputClock.lastKeyMs = android.os.SystemClock.uptimeMillis()
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    @Test fun bande_auDessusDeLaGrille_avecLesNombres() {
        mount()
        rule.onNodeWithTag("strip").assertIsDisplayed()
        val strip = rule.onNodeWithTag("strip").fetchSemanticsNode().boundsInRoot
        val grid = rule.onNodeWithTag("grid").fetchSemanticsNode().boundsInRoot
        assertTrue("la bande est au-dessus de la grille", strip.bottom <= grid.top)
        // Pleine largeur : la bande ne laisse pas de colonne à gauche.
        assertTrue(strip.width >= grid.width - 1f)
        rule.onNode(hasText("Action")).assertIsDisplayed()
        rule.onNode(hasText("120")).assertIsDisplayed()
        // La catégorie choisie a le focus à l'ouverture (et déclenche l'aperçu de sa catégorie).
        assertEquals(listOf("comedie"), previews)
    }

    @Test fun droite_parcourtLaBande_etLeFocusFaitLApercu() {
        mount()
        previews.clear()
        press(Key.DirectionRight, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals(listOf("familial"), previews)
        press(Key.DirectionLeft, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals(listOf("familial", "comedie"), previews)
    }

    @Test fun arabe_gaucheAvanceDansLaBande() {
        mount(rtl = true)
        previews.clear()
        press(Key.DirectionLeft, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals(listOf("familial"), previews)
    }

    @Test fun bas_valideLaCategorieEtPasseALaGrille() {
        mount()
        press(Key.DirectionDown, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals(listOf("comedie"), downs)
        rule.onNodeWithTag("grid").assertIsFocused()
    }
}
