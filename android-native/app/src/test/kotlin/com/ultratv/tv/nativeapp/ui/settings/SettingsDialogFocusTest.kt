package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.i18n.AppLang
import com.ultratv.tv.nativeapp.i18n.I18n
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.designStringsFor
import com.ultratv.tv.nativeapp.i18n.stringsFor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ultratv.tv.nativeapp.ui.common.InputClock
import com.ultratv.tv.nativeapp.ui.common.LocalOverlayHost
import com.ultratv.tv.nativeapp.ui.common.OverlayHost
import com.ultratv.tv.nativeapp.ui.common.OverlayLayer
import com.ultratv.tv.nativeapp.ui.common.ScreenFocusHost
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.PrefRow
import com.ultratv.tv.nativeapp.ui.design.SettingsCard
import com.ultratv.tv.nativeapp.ui.design.Ux
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fenêtre de choix fermée dans les Réglages (TV) : le focus revient sur la ligne qui l'a ouverte. Vu sur box en 1.3.86 : il
 * repartait sur la rubrique, à gauche ; ▼ changeait alors de rubrique au lieu de passer au réglage suivant.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi")
class SettingsDialogFocusTest {
    @get:Rule val rule = createComposeRule()

    private fun press(key: Key, code: Int) {
        InputClock.lastKeyCode = code
        InputClock.lastKeyMs = android.os.SystemClock.uptimeMillis()
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(500)
        rule.waitForIdle()
    }

    private fun focusedTag(): String? = rule.onAllNodes(isFocused(), useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()
        ?.let { n -> generateSequence(n) { it.parent }.firstNotNullOfOrNull { p -> if (SemanticsProperties.TestTag in p.config) p.config[SemanticsProperties.TestTag] else null } }

    @Test fun fenetreFermee_leFocusRevientSurLaLigne() {
        I18n.init(ApplicationProvider.getApplicationContext())
        val rubFocus = List(2) { FocusRequester() }
        rule.setContent {
            val overlays = remember { OverlayHost() }
            var open by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalDs provides designStringsFor(AppLang.French), LocalStrings provides stringsFor(AppLang.French), LocalOverlayHost provides overlays) {
                val inputMode = LocalInputModeManager.current
                SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                Box(Modifier.fillMaxSize().background(Ux.Bg)) {
                    ScreenFocusHost {
                        SettingsTvLayout(
                            title = "Réglages", rubs = listOf(SettingsRubUi(Icons.List, "Affichage", ""), SettingsRubUi(Icons.Play, "Lecture", "")),
                            selected = 0, onSelect = {}, rubFocus = rubFocus, modalOpen = overlays.hasModal,
                        ) {
                            SettingsCard {
                                PrefRow("Ligne 1", "A", Modifier.testTag("row-1")) {}
                                PrefRow("Ligne 2", "B", Modifier.testTag("row-2")) { open = true }
                            }
                            if (open) ChoiceDialog("Choix", listOf(1 to "Un", 2 to "Deux"), 1, { open = false }, { open = false })
                        }
                    }
                    OverlayLayer(overlays)
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        press(Key.DirectionRight, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        press(Key.DirectionDown, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("row-2", focusedTag())
        press(Key.DirectionCenter, android.view.KeyEvent.KEYCODE_DPAD_CENTER)
        rule.onNodeWithText("Deux").assertExists()
        press(Key.DirectionCenter, android.view.KeyEvent.KEYCODE_DPAD_CENTER)
        rule.onNodeWithText("Deux").assertDoesNotExist()
        assertEquals("row-2", focusedTag())
    }
}
