package com.ultratv.tv.nativeapp.ui.settings

import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.sourceEditTitle
import com.ultratv.tv.nativeapp.i18n.sourceEditSave
import com.ultratv.tv.nativeapp.i18n.sourceEditKeepLogin
import com.ultratv.tv.nativeapp.i18n.sourceEditPickFile
import com.ultratv.tv.nativeapp.i18n.sourceEditReplaceTitle
import com.ultratv.tv.nativeapp.i18n.sourceEditReplaceBody
import com.ultratv.tv.nativeapp.i18n.sourceEditReplaceConfirm
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.fieldMac
import com.ultratv.tv.nativeapp.i18n.fieldMediaKey
import com.ultratv.tv.nativeapp.i18n.fieldNasUrl
import com.ultratv.tv.nativeapp.i18n.fieldNasUser
import com.ultratv.tv.nativeapp.i18n.formSubNas
import com.ultratv.tv.nativeapp.i18n.nasChecking
import com.ultratv.tv.nativeapp.i18n.nasHint
import com.ultratv.tv.nativeapp.i18n.fieldMediaPass
import com.ultratv.tv.nativeapp.i18n.fieldMediaUrl
import com.ultratv.tv.nativeapp.i18n.fieldMediaUser
import com.ultratv.tv.nativeapp.i18n.formSubMediaServer
import com.ultratv.tv.nativeapp.i18n.mediaChecking
import com.ultratv.tv.nativeapp.i18n.mediaHint
import com.ultratv.tv.nativeapp.i18n.formSubPlex
import com.ultratv.tv.nativeapp.i18n.plexExpired
import com.ultratv.tv.nativeapp.i18n.plexFailed
import com.ultratv.tv.nativeapp.i18n.plexHint
import com.ultratv.tv.nativeapp.i18n.plexNoServer
import com.ultratv.tv.nativeapp.i18n.plexOpen
import com.ultratv.tv.nativeapp.i18n.plexRetry
import com.ultratv.tv.nativeapp.i18n.plexUnreachable
import com.ultratv.tv.nativeapp.i18n.plexWaiting
import com.ultratv.tv.nativeapp.i18n.mlibConnect
import com.ultratv.tv.nativeapp.i18n.mlibModeKey
import com.ultratv.tv.nativeapp.i18n.mlibModeLogin
import com.ultratv.tv.nativeapp.i18n.mlibPwNote
import com.ultratv.tv.nativeapp.i18n.mlibPlexExpires
import com.ultratv.tv.nativeapp.i18n.mlibPlexS1
import com.ultratv.tv.nativeapp.i18n.mlibPlexS2
import com.ultratv.tv.nativeapp.i18n.mlibPlexTitle
import com.ultratv.tv.nativeapp.i18n.fieldPortalLogin
import com.ultratv.tv.nativeapp.i18n.fieldPortalPassword
import com.ultratv.tv.nativeapp.i18n.fieldPortalUrl
import com.ultratv.tv.nativeapp.i18n.formSubStalker
import com.ultratv.tv.nativeapp.i18n.kindStalker
import com.ultratv.tv.nativeapp.i18n.macHint
import com.ultratv.tv.nativeapp.i18n.stalkerIdentityToggle
import com.ultratv.tv.nativeapp.i18n.stalkerIdentityHint
import com.ultratv.tv.nativeapp.i18n.stalkerFieldSerial
import com.ultratv.tv.nativeapp.i18n.stalkerFieldDeviceId
import com.ultratv.tv.nativeapp.i18n.stalkerFieldDeviceId2
import com.ultratv.tv.nativeapp.i18n.stalkerFieldSignature
import com.ultratv.tv.nativeapp.i18n.stalkerChecking
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.common.leaveOnVerticalDpad
import com.ultratv.tv.nativeapp.ui.common.modalFocusMemory
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx

/** Adresse http(s) exploitable : schéma http/https et un hôte non vide. */
fun isValidHttpUrl(raw: String): Boolean {
    val s = raw.trim()
    if (!(s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true))) return false
    val host = runCatching { java.net.URI(s).host }.getOrNull()
    return !host.isNullOrBlank()
}

/**
 * Formulaire modal (maquette AjoutSource) : 1000 px, en-tête icône + titre + sous-titre, champs de 72 px,
 * « Annuler » / « Ajouter et synchroniser » à droite, aide télécommande en pied.
 * Les champs de saisie n'apparaissent que dans ces dialogues : défiler les Réglages au D-pad
 * ne tombe jamais sur un champ qui ferait surgir le clavier.
 */
@Composable
fun AddProviderDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    canSubmit: Boolean,
    icon: String = Icons.Monitor,
    subtitle: String? = null,
    submitLabel: String? = null,
    /** Retour télécommande (par défaut : comme « Annuler »). */
    onBack: (() -> Unit)? = null,
    /** Étape de l'assistant « Ma bibliothèque » (1 à 3) : affiche le bandeau d'étapes en tête ; null = dialogue ordinaire. */
    step: Int? = null,
    content: @Composable () -> Unit,
) {
    val S = LocalStrings.current
    val D = LocalDs.current
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val submitFocus = remember { FocusRequester() }
    val attempted = remember { mutableStateOf(false) }
    val submit = { if (canSubmit) onSubmit() else attempted.value = true }
    ModalFocusScope(onBack = onBack ?: onDismiss, modifier = Modifier.background(Ux.Scrim)) {
        if (touch) {
            // Tactile : en-tête et champs DÉFILENT, les boutons restent épinglés en bas, au-dessus du clavier système (imePadding via les insets).
            CompositionLocalProvider(LocalSubmitAttempted provides attempted, LocalFormSubmit provides submit) {
            // Cause du « tout est bloqué » : les insets (barres + clavier) étaient appliqués DANS la carte, sans jamais la
            // remonter ; le clavier recouvrait le champ actif. Ici le conteneur plein écran absorbe safeDrawing (clavier compris,
            // imePadding), la carte se recentre dans l'espace restant et son contenu défile.
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth(0.94f).widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Ux.SurfaceDeep),
            ) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (step != null) WizardSteps(step)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Ux.Accent), contentAlignment = Alignment.Center) { DIcon(icon, 22.dp, Ux.White, strokeWidth = 2f) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ux.Text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (subtitle != null) Text(subtitle, fontFamily = Manrope, fontSize = 13.sp, color = Ux.Text3, maxLines = 2)
                        }
                    }
                    content()
                    Spacer(Modifier.height(4.dp))
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Petits écrans : « Ajouter et synchroniser » était coupé (« Ajouter et ») ; le bouton principal prend toute la
                    // place restante et son libellé passe sur deux lignes si besoin.
                    FocusSurface(onClick = onDismiss, shape = RoundedCornerShape(24.dp), bg = Ux.Surface2, modifier = Modifier.heightIn(min = 48.dp).testTag("dialog-cancel")) { _ ->
                        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { Text(S.cancel, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Ux.Text, maxLines = 1) }
                    }
                    FocusSurface(onClick = submit, shape = RoundedCornerShape(24.dp), bg = if (canSubmit) Ux.Cta else Ux.Surface, modifier = Modifier.heightIn(min = 48.dp).weight(1f).testTag("dialog-submit")) { _ ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                            Text(submitLabel ?: D.addAndSync, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 2,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = if (canSubmit) Ux.TextOnLight else Ux.Muted)
                        }
                    }
                }
            }
            }
            }
        } else {
        // Le dialogue tient TOUJOURS dans l'écran (hauteur moins marges de sécurité) : le contenu défile,
        // l'en-tête et les boutons restent épinglés, donc visibles et focalisables quelle que soit l'échelle de police.
        // Clavier à l'écran : la fenêtre n'est pas redimensionnée (elle est seulement « panoramiquée »), donc le dialogue se limite
        // lui-même à l'espace au-dessus du clavier et se cale en haut tant qu'il est visible : les boutons restent atteignables.
        val fieldFocused = remember { mutableStateOf(false) }
        val measured = rememberImeHeight()
        // Clavier demandé (OK sur un champ) : certaines box (Skyworth…) n'annoncent pas la hauteur de leur clavier, la
        // mesure reste à 0 alors qu'il couvre la moitié basse de l'écran. On estime alors 55 % de la hauteur, jusqu'à ce
        // qu'une touche parvienne de nouveau à l'appli (clavier fermé : tant qu'il est ouvert, il reçoit les touches).
        // Sans demande, pas d'estimation : un champ simplement focalisé n'ouvre pas le clavier sur TV.
        val imeAskedAt = remember { mutableStateOf(0L) }
        LaunchedEffect(imeAskedAt.value) {
            val at = imeAskedAt.value
            if (at > 0) while (true) {
                kotlinx.coroutines.delay(150)
                if (com.ultratv.tv.nativeapp.ui.common.InputClock.lastKeyMs > at) { imeAskedAt.value = 0L; break }
            }
        }
        val imeHeight = if (measured > 0.dp) measured
            else if (imeAskedAt.value > 0) (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.55f).dp
            else 0.dp
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = if (imeHeight > 0.dp) Alignment.TopCenter else Alignment.Center) {
            val safeV = androidx.compose.foundation.layout.PaddingValues(0.dp).let { com.ultratv.tv.nativeapp.ui.common.LocalSafeArea.current.calculateTopPadding() }
            // Clavier affiché : il prend plus de la moitié de l'écran d'une TV. Mode COMPACT (titre + champs seulement,
            // marges réduites) : sinon icône, sous-titre, boutons et aides écrasaient les champs (chevauchements). Les
            // boutons reviennent dès que le clavier se ferme (Retour), « Suivant » / « OK » du clavier passent au champ suivant.
            val compact = imeHeight > 0.dp   // clavier mesuré, ou demandé par OK sur un champ
            val maxH = (maxHeight - safeV * 2 - imeHeight).coerceAtLeast(if (compact) 160.dp else 240.dp)
            Box(Modifier.padding(top = if (imeHeight > 0.dp) safeV else 0.dp)) {
            CompositionLocalProvider(LocalSubmitFocus provides submitFocus, LocalSubmitAttempted provides attempted, LocalFieldFocused provides fieldFocused, LocalImeAskedAt provides imeAskedAt) {
                Column(
                    modifier = Modifier
                        .width(1000.design)
                        .heightIn(max = maxH)
                        .clip(RoundedCornerShape(32.design))
                        .background(Ux.SurfaceDeep)
                        .border(1.design, Ux.Surface2, RoundedCornerShape(32.design))
                        .padding(horizontal = 56.design, vertical = if (compact) 20.design else 40.design),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 14.design else 24.design),
                ) {
                    if (step != null && !compact) WizardSteps(step)
                    if (compact) {
                        Text(title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 28.spx, color = Ux.Text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.design)) {
                        Box(Modifier.size(64.design).clip(RoundedCornerShape(16.design)).background(Ux.Accent), contentAlignment = Alignment.Center) {
                            DIcon(icon, 32.design, Ux.White, strokeWidth = 2f)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.design)) {
                            Text(title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 40.spx, color = Ux.Text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (subtitle != null) Text(subtitle, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 1)
                        }
                    }
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(24.design),
                    ) { content() }
                    if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(20.design, Alignment.End), modifier = Modifier.fillMaxWidth().padding(top = 4.design)) {
                        FocusSurface(onClick = onDismiss, shape = RoundedCornerShape(36.design), bg = Ux.Surface2, modifier = Modifier.height(72.design).testTag("dialog-cancel")) { f ->
                            Box(Modifier.height(72.design).padding(horizontal = 36.design), contentAlignment = Alignment.Center) {
                                Text(S.cancel, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 24.spx, color = if (f) Ux.TextOnLight else Ux.Text)
                            }
                        }
                        FocusSurface(onClick = submit, shape = RoundedCornerShape(36.design), bg = if (canSubmit) Ux.Cta else Ux.Surface, modifier = Modifier.height(72.design).focusRequester(submitFocus).testTag("dialog-submit")) { f ->
                            Box(Modifier.height(72.design).padding(horizontal = 44.design), contentAlignment = Alignment.Center) {
                                Text(submitLabel ?: D.addAndSync, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 24.spx,
                                    color = when { !canSubmit -> Ux.Muted; f || canSubmit -> Ux.TextOnLight; else -> Ux.Text })
                            }
                        }
                    }
                    if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(32.design)) {
                        Text(D.formHintFields, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 1)
                        Text(D.formHintIme, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 1)
                        Text(D.formHintBack, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 1)
                    }
                }
            }
            }
        }
        }
    }
}

/** Hauteur du clavier à l'écran (0 s'il est masqué), lue sur les insets racine de la fenêtre. */
@Composable
private fun rememberImeHeight(): androidx.compose.ui.unit.Dp {
    val view = androidx.compose.ui.platform.LocalView.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var px by remember { mutableStateOf(0) }
    LaunchedEffect(view) {
        while (true) {
            val ins = androidx.core.view.ViewCompat.getRootWindowInsets(view)
            px = if (ins?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true) ins.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom else 0
            kotlinx.coroutines.delay(120)
        }
    }
    return with(density) { px.toDp() }
}

/** Instant (uptime) où le clavier a été demandé par OK sur un champ, 0 sinon : voir l'estimation du clavier. */
private val LocalImeAskedAt = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableState<Long>?> { null }

/** Bouton principal du dialogue courant : cible de « ▼ » et de l'action IME « OK » sur le dernier champ. */
private val LocalSubmitAttempted = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableState<Boolean>?> { null }
private val LocalFieldFocused = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableState<Boolean>?> { null }
private val LocalSubmitFocus = androidx.compose.runtime.compositionLocalOf<FocusRequester?> { null }
/** Validation depuis le clavier (« OK / Terminé ») : même chemin que le bouton d'envoi. */
val LocalFormSubmit = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

/**
 * Champ texte de formulaire. D-pad haut/bas le quittent toujours ([leaveOnVerticalDpad]) ;
 * l'action IME « Suivant » descend au champ suivant, « OK » ([last]) descend sur « Ajouter ».
 * [required] : « Champ requis » apparaît quand le champ est vide après l'avoir quitté.
 */
@Composable
fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
    autoFocus: Boolean = false,
    last: Boolean = false,
    error: String? = null,
    required: Boolean = false,
    testTag: String? = null,
    /** Affichage mis en forme sans toucher à la valeur (ex. « : » d'une adresse MAC, voir [MacVisualTransformation]). */
    visual: VisualTransformation? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    val D = LocalDs.current
    val bring = remember { BringIntoViewRequester() }
    val fieldFocusedState = LocalFieldFocused.current
    androidx.compose.runtime.DisposableEffect(focused) { if (focused) fieldFocusedState?.value = true; onDispose { if (focused) fieldFocusedState?.value = false } }
    val imeAskedAt = LocalImeAskedAt.current
    // Fenêtre passée en compact (clavier) : le champ en cours de saisie est ramené dans la partie visible.
    LaunchedEffect(focused, (imeAskedAt?.value ?: 0L) > 0) {
        if (focused && (imeAskedAt?.value ?: 0L) > 0) { kotlinx.coroutines.delay(120); runCatching { bring.bringIntoView() } }
    }
    val submit = LocalSubmitFocus.current
    val formSubmit = LocalFormSubmit.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val fieldScope = androidx.compose.runtime.rememberCoroutineScope()
    // « Visité puis quitté vide » : l'erreur ne s'affiche JAMAIS à l'ouverture, seulement après un passage dans le champ.
    var settled by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(false) }
    val attempted = LocalSubmitAttempted.current?.value == true
    androidx.compose.runtime.LaunchedEffect(focused) {
        if (focused) { runCatching { bring.bringIntoView() }; kotlinx.coroutines.delay(300); settled = true }
        else if (settled) touched = true   // quitté après y être réellement resté (pas un transfert de focus à l'ouverture)
    }
    // Focus initial sur le champ principal : sans cela le D-pad reste derrière le dialogue.
    LaunchedEffect(autoFocus) {
        if (autoFocus) runCatching { focusRequester.requestFocus() }
    }
    val shownError = error ?: if (required && value.isBlank() && !focused && (touched || attempted)) D.fieldRequired else null
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    // bringIntoView porte sur label + champ (et non sur le seul champ) : le libellé reste visible clavier ouvert.
    Column(verticalArrangement = Arrangement.spacedBy(if (touch) 6.dp else 10.design), modifier = Modifier.fillMaxWidth().bringIntoViewRequester(bring)) {
        Text(label, color = if (focused) Ux.Text else Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = if (touch) 13.sp else 22.spx)
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (touch) 52.dp else 72.design)
                .clip(RoundedCornerShape(18.design))
                .background(Ux.Surface)
                .then(
                    when {
                        focused -> Modifier.border(4.design, Ux.Accent, RoundedCornerShape(18.design))
                        shownError != null -> Modifier.border(2.design, Color(0xFFEF4444), RoundedCornerShape(18.design))
                        else -> Modifier
                    },
                )
                .padding(horizontal = 24.design),
            contentAlignment = Alignment.CenterStart,
        ) {
            // Clavier système des TV (souvent plein écran) : il ne montrait que le texte saisi, sans dire quel champ on remplit
            // (adresse, utilisateur, mot de passe). Le nom du champ lui est transmis (hintText), et on lui demande de ne pas
            // masquer l'écran (pas de zone d'extraction) : le libellé et le champ restent visibles au-dessus du clavier.
            FieldImeLabel(label, last) { BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Ux.Text, fontFamily = Manrope, fontSize = if (touch) 16.sp else 24.spx),
                cursorBrush = SolidColor(Ux.Accent),
                visualTransformation = visual ?: if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (password) KeyboardType.Password else keyboardType,
                    imeAction = if (last) ImeAction.Done else ImeAction.Next,
                    autoCorrect = false,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { fm.moveFocus(FocusDirection.Down) },
                    // « Précédent » du clavier plein écran (Fire TV) : champ d'avant, clavier gardé.
                    onPrevious = { fm.moveFocus(FocusDirection.Up) },
                    // « OK / Terminé » : valide (tactile) ou ferme le clavier puis va sur le bouton principal (TV : les boutons
                    // ne sont affichés qu'une fois le clavier fermé, mode compact).
                    onDone = {
                        imeAskedAt?.value = 0L
                        if (formSubmit != null) formSubmit()
                        else if (submit != null) { keyboard?.hide(); fieldScope.launch { repeat(10) { kotlinx.coroutines.delay(80); if (runCatching { submit.requestFocus() }.isSuccess) return@launch } } }
                        else fm.moveFocus(FocusDirection.Down)
                    },
                ),
                interactionSource = interaction,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .modalFocusMemory(focusRequester)
                    .onPreviewKeyEvent { ev ->
                        // OK sur le champ : le clavier va s'ouvrir (la touche n'est pas consommée).
                        if (ev.type == KeyEventType.KeyDown && (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter))
                            imeAskedAt?.value = android.os.SystemClock.uptimeMillis() + 1
                        false
                    }
                    .then(
                        if (last && submit != null) Modifier.onPreviewKeyEvent { ev ->
                            // ▼ depuis le dernier champ : droit sur le bouton principal (et non sur « Annuler »).
                            if (ev.key == Key.DirectionDown) {
                                if (ev.type == KeyEventType.KeyDown && runCatching { submit.requestFocus() }.isFailure) {
                                    // Bouton absent (clavier ouvert, mode compact) : on ferme le clavier, puis on y va.
                                    keyboard?.hide(); fieldScope.launch { repeat(10) { kotlinx.coroutines.delay(80); if (runCatching { submit.requestFocus() }.isSuccess) return@launch } }
                                }
                                true
                            } else false
                        } else Modifier,
                    )
                    .leaveOnVerticalDpad()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                decorationBox = { inner ->
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, color = Ux.Muted, fontFamily = Manrope, fontSize = if (touch) 16.sp else 24.spx, maxLines = 1)
                    }
                    inner()
                },
            ) }
        }
        if (shownError != null) {
            Text(shownError, color = Ux.Err, fontFamily = Manrope, fontSize = if (touch) 12.sp else 22.spx)
        }
    }
}

@Composable
fun XtreamDialog(onDismiss: () -> Unit, initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill? = null, busy: Boolean = false, onSubmit: (name: String, url: String, user: String, pass: String) -> Unit) {
    // [initial] : « Modifier » une source existante (formulaire prérempli, mot de passe masqué).
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var user by remember { mutableStateOf(initial?.user.orEmpty()) }
    var pass by remember { mutableStateOf(initial?.password.orEmpty()) }
    val S = LocalStrings.current
    val D = LocalDs.current
    val fullUrl = com.ultratv.tv.nativeapp.data.net.withHttpScheme(url)
    val urlOk = url.isBlank() || isValidHttpUrl(fullUrl)
    val canSubmit = isValidHttpUrl(fullUrl) && user.isNotBlank() && pass.isNotBlank() && !busy
    AddProviderDialog(
        title = "Xtream Codes",
        subtitle = if (initial != null) D.sourceEditTitle else D.formSubXtream,
        icon = Icons.Monitor,
        onDismiss = onDismiss,
        onSubmit = { if (!busy) onSubmit(name, fullUrl, user, pass) },
        canSubmit = canSubmit,
        submitLabel = if (initial != null) D.sourceEditSave else null,
    ) {
        // Ordre de la maquette : nom (facultatif), serveur, identifiant, mot de passe. Le focus initial est sur le serveur.
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, testTag = "field-name")
        FormField(S.fieldServerUrl, url, { url = it }, keyboardType = KeyboardType.Uri,
            placeholder = "http://serveur:port", autoFocus = true, required = true,
            error = if (urlOk) null else S.wiz.invalidUrl, testTag = "field-url")
        FormField(S.fieldUsername, user, { user = it }, required = true, placeholder = S.fieldUsername, testTag = "field-user")
        FormField(S.fieldPassword, pass, { pass = it }, password = true, last = true, required = true, placeholder = "••••••••", testTag = "field-pass")
    }
}

@Composable
fun M3uDialog(onDismiss: () -> Unit, initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill? = null, busy: Boolean = false, onSubmit: (name: String, url: String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    val S = LocalStrings.current
    val D = LocalDs.current
    val fullUrl = com.ultratv.tv.nativeapp.data.net.withHttpScheme(url)
    val urlOk = url.isBlank() || isValidHttpUrl(fullUrl)
    val recognized = com.ultratv.tv.nativeapp.data.net.XtreamUrl.parse(fullUrl) != null
    AddProviderDialog(
        title = "M3U",
        subtitle = if (initial != null) D.sourceEditTitle else D.formSubM3u,
        icon = Icons.List,
        onDismiss = onDismiss,
        onSubmit = { if (!busy) onSubmit(name, fullUrl) },
        canSubmit = isValidHttpUrl(fullUrl) && !busy,
        submitLabel = if (initial != null) D.sourceEditSave else null,
    ) {
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, testTag = "field-name")
        FormField(S.fieldPlaylistUrl, url, { url = it }, keyboardType = KeyboardType.Uri,
            placeholder = "https://hote.tld/liste.m3u", autoFocus = true, last = true, required = true,
            error = if (urlOk) null else S.wiz.invalidUrl, testTag = "field-url")
        if (recognized) Text(D.xtreamRecognized, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 2, modifier = Modifier.testTag("xtream-recognized"))
    }
}

/**
 * Adresse MAC saisie à la télécommande : la valeur ne contient QUE les 12 chiffres hexadécimaux, les « : » sont
 * seulement affichés (le curseur reste juste, aucun séparateur à taper ni à effacer).
 */
object MacVisualTransformation : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val raw = text.text
        val out = raw.chunked(2).joinToString(":")
        val mapping = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = (offset + if (offset <= 0) 0 else (offset - 1) / 2).coerceIn(0, out.length)
            override fun transformedToOriginal(offset: Int): Int = (offset - offset / 3).coerceIn(0, raw.length)
        }
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(out), mapping)
    }
}

/**
 * Saisie MAC → 12 chiffres hexadécimaux au plus, en majuscules (tout autre caractère est ignoré). Le champ est prérempli avec
 * 00:1A:79 : qui tape sa MAC complète derrière (clavier plein écran des Fire TV, on ne voit pas le champ) obtenait
 * « 00:1A:79:00:1A:79 » et le portail refusait. 18 chiffres ou plus = préfixe + MAC complète : on garde les 12 derniers.
 */
internal fun macDigits(input: String): String {
    val d = input.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.uppercase()
    return if (d.length >= 18) d.takeLast(12) else d.take(12)
}

/**
 * « Portail Stalker (MAC) » : adresse du portail, MAC (préremplie avec le préfixe des boîtiers MAG 00:1A:79), identifiant et
 * mot de passe facultatifs. [onSubmit] reçoit la MAC normalisée ; le dialogue reste ouvert pendant la vérification
 * ([busy]) et se ferme quand l'appelant a fini.
 */
@Composable
fun StalkerDialog(onDismiss: () -> Unit, busy: Boolean = false, onBack: (() -> Unit)? = null, initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill? = null, onSubmit: (name: String, portal: String, mac: String, login: String, pass: String, identity: com.ultratv.tv.nativeapp.data.stalker.StalkerIdentity) -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var mac by remember { mutableStateOf(initial?.mac?.let(::macDigits)?.takeIf { it.isNotEmpty() } ?: com.ultratv.tv.nativeapp.data.stalker.StalkerMac.DEFAULT_PREFIX.filter { it != ':' }) }
    var login by remember { mutableStateOf(initial?.login.orEmpty()) }
    var pass by remember { mutableStateOf(initial?.password.orEmpty()) }
    // Identité de boîtier (facultative, repliée) : à recopier d'un autre lecteur quand le portail y lie l'abonnement.
    val id0 = initial?.identity
    var showIdentity by remember { mutableStateOf(id0 != null && !id0.isEmpty) }
    var sn by remember { mutableStateOf(id0?.sn.orEmpty()) }
    var devId by remember { mutableStateOf(id0?.deviceId.orEmpty()) }
    var devId2 by remember { mutableStateOf(id0?.deviceId2.orEmpty()) }
    var signature by remember { mutableStateOf(id0?.signature.orEmpty()) }
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val S = LocalStrings.current
    val D = LocalDs.current
    val fullUrl = com.ultratv.tv.nativeapp.data.net.withHttpScheme(url)
    val urlOk = url.isBlank() || isValidHttpUrl(fullUrl)
    val macOk = mac.length == 12
    AddProviderDialog(
        title = D.kindStalker,
        subtitle = if (initial != null) D.sourceEditTitle else D.formSubStalker,
        icon = Icons.Monitor,
        onDismiss = onDismiss,
        onSubmit = { if (!busy) onSubmit(name, fullUrl, mac.chunked(2).joinToString(":"), login.trim(), pass, com.ultratv.tv.nativeapp.data.stalker.StalkerIdentity(sn, devId, devId2, signature).trimmed()) },
        canSubmit = isValidHttpUrl(fullUrl) && macOk && !busy,
        submitLabel = if (busy) D.stalkerChecking else if (initial != null) D.sourceEditSave else null,
        onBack = onBack,
    ) {
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, testTag = "field-name")
        FormField(D.fieldPortalUrl, url, { url = it }, keyboardType = KeyboardType.Uri,
            placeholder = "http://portail:8080/c/", autoFocus = true, required = true,
            error = if (urlOk) null else S.wiz.invalidUrl, testTag = "field-url")
        FormField(D.fieldMac, mac, { mac = macDigits(it) }, keyboardType = KeyboardType.Ascii,
            placeholder = "00:1A:79:XX:XX:XX", required = true, visual = MacVisualTransformation, testTag = "field-mac")
        Text(D.macHint, fontFamily = Manrope, fontSize = 20.spx, color = Ux.Text3, maxLines = 2)
        FormField(D.fieldPortalLogin, login, { login = it }, testTag = "field-login")
        FormField(D.fieldPortalPassword, pass, { pass = it }, password = true, last = !showIdentity, placeholder = "••••••••", testTag = "field-pass")
        FocusSurface(onClick = { showIdentity = !showIdentity }, shape = RoundedCornerShape(if (touch) 12.dp else 14.design), bg = Ux.Surface2, modifier = Modifier.fillMaxWidth().testTag("identity-toggle")) { f ->
            Box(Modifier.fillMaxWidth().padding(vertical = if (touch) 10.dp else 14.design), contentAlignment = Alignment.Center) {
                Text((if (showIdentity) "▾ " else "▸ ") + D.stalkerIdentityToggle, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = if (touch) 14.sp else 20.spx,
                    color = if (f) Ux.TextOnLight else Ux.Text, maxLines = 1)
            }
        }
        if (showIdentity) {
            Text(D.stalkerIdentityHint, fontFamily = Manrope, fontSize = 20.spx, color = Ux.Text3, maxLines = 3)
            FormField(D.stalkerFieldSerial, sn, { sn = it }, keyboardType = KeyboardType.Ascii, testTag = "field-sn")
            FormField(D.stalkerFieldDeviceId, devId, { devId = it }, keyboardType = KeyboardType.Ascii, testTag = "field-device-id")
            FormField(D.stalkerFieldDeviceId2, devId2, { devId2 = it }, keyboardType = KeyboardType.Ascii, testTag = "field-device-id2")
            FormField(D.stalkerFieldSignature, signature, { signature = it }, keyboardType = KeyboardType.Ascii, last = true, testTag = "field-signature")
        }
    }
}

/**
 * Serveur Jellyfin ou Emby ([title] = nom propre du serveur), étape 2 de l'assistant : adresse (préremplie par [initialUrl] quand le
 * serveur a été détecté), bascule Identifiant / Clé API, puis les champs correspondants. Le dialogue reste ouvert pendant la
 * connexion ([busy]) et se ferme quand l'appelant a fini (échec : message, le dialogue reste ouvert).
 */
@Composable
fun MediaServerDialog(title: String, onDismiss: () -> Unit, busy: Boolean = false, onBack: (() -> Unit)? = null, initialUrl: String = "", initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill? = null, onSubmit: (name: String, server: String, user: String, pass: String, apiKey: String) -> Unit) {
    // [initial] : « Modifier » ; identifiants vides = connexion actuelle gardée (seuls le nom et l'adresse changent).
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url ?: initialUrl) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    // Identifiant + mot de passe, ou clé API seule.
    var useKey by remember { mutableStateOf(false) }
    val S = LocalStrings.current
    val D = LocalDs.current
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val urlOk = url.isBlank() || com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.normalizeServerUrl(url) != null
    val credsOk = if (useKey) key.isNotBlank() else (user.isNotBlank() && pass.isNotBlank())
    val editing = initial != null
    val keepLogin = editing && user.isBlank() && pass.isEmpty() && key.isBlank()
    AddProviderDialog(
        title = title,
        subtitle = if (editing) D.sourceEditTitle else D.formSubMediaServer,
        icon = Icons.Monitor,
        onDismiss = onDismiss,
        onSubmit = { if (!busy) onSubmit(name, url.trim(), if (useKey) "" else user.trim(), if (useKey) "" else pass, if (useKey) key.trim() else "") },
        canSubmit = com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.normalizeServerUrl(url) != null && (credsOk || keepLogin) && !busy,
        submitLabel = if (busy) D.mediaChecking else if (editing) D.sourceEditSave else D.mlibConnect,
        onBack = onBack,
        step = if (editing) null else 2,
    ) {
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, testTag = "field-name")
        FormField(D.fieldMediaUrl, url, { url = it }, keyboardType = KeyboardType.Uri,
            placeholder = "http://192.168.1.10:8096", autoFocus = initialUrl.isBlank(), required = true,
            error = if (urlOk) null else S.wiz.invalidUrl, testTag = "field-url")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (touch) 8.dp else 10.design)) {
            for ((isKey, label) in listOf(false to D.mlibModeLogin, true to D.mlibModeKey)) {
                FocusSurface(onClick = { useKey = isKey }, shape = RoundedCornerShape(if (touch) 12.dp else 14.design), bg = if (useKey == isKey) Ux.Cta else Ux.Surface2, modifier = Modifier.weight(1f).testTag(if (isKey) "mode-key" else "mode-login")) { f ->
                    Box(Modifier.fillMaxWidth().padding(vertical = if (touch) 10.dp else 14.design), contentAlignment = Alignment.Center) {
                        Text(label, fontFamily = Manrope, fontWeight = if (useKey == isKey) FontWeight.ExtraBold else FontWeight.Bold, fontSize = if (touch) 14.sp else 20.spx,
                            color = if (useKey == isKey || f) Ux.TextOnLight else Ux.Text, maxLines = 1)
                    }
                }
            }
        }
        if (useKey) FormField(D.fieldMediaKey, key, { key = it }, password = true, last = true, testTag = "field-key")
        else {
            FormField(D.fieldMediaUser, user, { user = it }, testTag = "field-user")
            FormField(D.fieldMediaPass, pass, { pass = it }, password = true, last = true, placeholder = "••••••••", testTag = "field-pass")
        }
        if (editing) Text(D.sourceEditKeepLogin, fontFamily = Manrope, fontSize = if (touch) 12.sp else 20.spx, color = Ux.Text3, maxLines = 2)
        Text(D.mlibPwNote, fontFamily = Manrope, fontSize = if (touch) 12.sp else 20.spx, color = Ux.Text3, maxLines = 3)
    }
}

/**
 * Connexion Plex par code PIN : le code est affiché en grand avec l'adresse plex.tv/link et un QR code ; le dialogue
 * se ferme quand le serveur est ajouté (géré par l'appelant). Un message clair en cas d'expiration, d'échec ou de
 * serveur injoignable, avec « Nouveau code ». Le choix du serveur (plusieurs sur le compte) est géré par l'appelant.
 */
@Composable
fun PlexDialog(state: PlexUi, onDismiss: () -> Unit, onRetry: () -> Unit) {
    val D = LocalDs.current
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val retry = state is PlexUi.Expired || state is PlexUi.Failed || state is PlexUi.NoServer || state is PlexUi.Unreachable
    AddProviderDialog(
        title = D.mlibPlexTitle,
        subtitle = D.formSubPlex,
        icon = Icons.Monitor,
        onDismiss = onDismiss,
        onSubmit = { if (retry || state is PlexUi.Waiting) onRetry() },
        // « Nouveau code » est toujours possible tant que la connexion n'est pas en cours d'ajout.
        canSubmit = retry || state is PlexUi.Waiting,
        submitLabel = if (retry || state is PlexUi.Waiting) D.plexRetry else if (state is PlexUi.Adding) D.mediaChecking else null,
        onBack = onDismiss,
        step = 2,
    ) {
        when (state) {
            is PlexUi.Waiting -> {
                Text("1. " + D.mlibPlexS1, fontFamily = Manrope, fontSize = if (touch) 14.sp else 24.spx, color = Ux.Text2, maxLines = 3)
                Text("2. " + D.mlibPlexS2, fontFamily = Manrope, fontSize = if (touch) 14.sp else 24.spx, color = Ux.Text2, maxLines = 2)
                val code: @Composable () -> Unit = {
                    // Code en grand : une case par caractère (maquette Plex).
                    Row(horizontalArrangement = Arrangement.spacedBy(if (touch) 6.dp else 12.design), modifier = Modifier.testTag("plex-code")) {
                        state.code.forEach { c ->
                            Box(
                                Modifier.size(width = if (touch) 44.dp else 92.design, height = if (touch) 58.dp else 120.design)
                                    .clip(RoundedCornerShape(if (touch) 12.dp else 20.design)).background(Ux.Bg).border(2.design, Ux.Line, RoundedCornerShape(if (touch) 12.dp else 20.design)),
                                contentAlignment = Alignment.Center,
                            ) { Text(c.toString(), fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = if (touch) 28.sp else 64.spx, color = Ux.Text, maxLines = 1) }
                        }
                    }
                }
                val qr: @Composable () -> Unit = { com.ultratv.tv.nativeapp.ui.design.QrCode(com.ultratv.tv.nativeapp.data.mediaserver.Plex.LINK_URL, if (touch) 120.dp else 200.design) }
                if (touch) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { code(); qr() }
                else Row(horizontalArrangement = Arrangement.spacedBy(40.design), verticalAlignment = Alignment.CenterVertically) { code(); qr() }
                // Compte à rebours d'expiration du code (15 min côté plex.tv).
                val startedAt = remember(state.code) { System.currentTimeMillis() }
                var now by remember(state.code) { mutableStateOf(startedAt) }
                androidx.compose.runtime.LaunchedEffect(state.code) { while (true) { kotlinx.coroutines.delay(1_000); now = System.currentTimeMillis() } }
                Text(D.mlibPlexExpires(com.ultratv.tv.nativeapp.data.discovery.MediaLibraryLogic.countdown(com.ultratv.tv.nativeapp.data.mediaserver.Plex.PIN_TTL_MS - (now - startedAt))),
                    fontFamily = Manrope, fontSize = if (touch) 13.sp else 21.spx, color = Ux.Text3, maxLines = 2)
            }
            PlexUi.Expired -> Text(D.plexExpired, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 3)
            PlexUi.NoServer -> Text(D.plexNoServer, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 3)
            PlexUi.Unreachable -> Text(D.plexUnreachable, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 3)
            PlexUi.Failed -> Text(D.plexFailed, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 3)
            else -> Text(D.mediaChecking, fontFamily = Manrope, fontSize = 22.spx, color = Ux.Text3, maxLines = 1)
        }
        Text(D.plexHint, fontFamily = Manrope, fontSize = if (touch) 12.sp else 20.spx, color = Ux.Text3, maxLines = 3)
    }
}

/**
 * Partage réseau NAS (SMB) : adresse `smb://hôte/partage[/dossier]`, identifiant et mot de passe (vides = invité). Le dialogue reste
 * ouvert pendant la connexion ([busy]) et se ferme quand l'appelant a fini (échec : message, le dialogue reste ouvert).
 */
@Composable
fun NasDialog(onDismiss: () -> Unit, busy: Boolean = false, onBack: (() -> Unit)? = null, initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill? = null, onSubmit: (name: String, address: String, user: String, pass: String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var user by remember { mutableStateOf(initial?.user.orEmpty()) }
    var pass by remember { mutableStateOf(initial?.password.orEmpty()) }
    val S = LocalStrings.current
    val D = LocalDs.current
    val parsed = com.ultratv.tv.nativeapp.data.nas.Nas.parseAddress(url)
    AddProviderDialog(
        title = "NAS (SMB)",
        subtitle = if (initial != null) D.sourceEditTitle else D.formSubNas,
        icon = Icons.Monitor,
        onDismiss = onDismiss,
        onSubmit = { if (!busy) onSubmit(name, url.trim(), user.trim(), pass) },
        canSubmit = parsed != null && !busy,
        submitLabel = if (busy) D.nasChecking else if (initial != null) D.sourceEditSave else null,
        onBack = onBack,
        step = if (initial != null) null else 2,
    ) {
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, testTag = "field-name")
        FormField(D.fieldNasUrl, url, { url = it }, keyboardType = KeyboardType.Uri,
            placeholder = "smb://192.168.1.20/video", autoFocus = true, required = true,
            error = if (url.isBlank() || parsed != null) null else S.wiz.invalidUrl, testTag = "field-url")
        FormField(D.fieldNasUser, user, { user = it }, testTag = "field-user")
        FormField(D.fieldMediaPass, pass, { pass = it }, password = true, last = true, placeholder = "••••••••", testTag = "field-pass")
        Text(D.nasHint, fontFamily = Manrope, fontSize = 20.spx, color = Ux.Text3, maxLines = 3)
    }
}

/**
 * Transmet au clavier système le nom du champ ([label], affiché par le clavier plein écran des TV) et lui demande de ne pas
 * prendre tout l'écran : sans cela, on tapait l'adresse, l'utilisateur ou le mot de passe sans savoir lequel.
 */
/** Clavier qui doit garder sa propre zone de texte : celui des Fire TV (Amazon), toujours affiché en grand. */
internal fun keepsImeTextArea(manufacturer: String?): Boolean = manufacturer.equals("Amazon", ignoreCase = true)

private val keepImeTextArea: Boolean by lazy { keepsImeTextArea(android.os.Build.MANUFACTURER) }

/**
 * Options du clavier pour un champ de formulaire : nom du champ gardé à l'écran (sauf Fire TV, voir [keepsImeTextArea]) et
 * champs voisins annoncés (NAVIGATE_NEXT / NAVIGATE_PREVIOUS) : le clavier plein écran des TV (Fire TV en tête) propose alors
 * « Suivant » / « Précédent », et TOUS les champs restent atteignables sans refermer le clavier.
 */
internal fun formImeOptions(base: Int, keepTextArea: Boolean, last: Boolean): Int {
    var o = base or android.view.inputmethod.EditorInfo.IME_FLAG_NAVIGATE_PREVIOUS
    if (!last) o = o or android.view.inputmethod.EditorInfo.IME_FLAG_NAVIGATE_NEXT
    if (!keepTextArea) o = o or android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI or android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN
    return o
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun FieldImeLabel(label: String, last: Boolean = false, content: @Composable () -> Unit) {
    androidx.compose.ui.platform.InterceptPlatformTextInput(
        interceptor = { request, next ->
            next.startInputMethod(object : androidx.compose.ui.platform.PlatformTextInputMethodRequest {
                override fun createInputConnection(outAttributes: android.view.inputmethod.EditorInfo): android.view.inputmethod.InputConnection {
                    val ic = request.createInputConnection(outAttributes)
                    outAttributes.hintText = label
                    // Fire TV : le clavier Amazon reste en grand par-dessus l'écran quoi qu'on demande ; sans sa zone de texte
                    // (NO_EXTRACT_UI) on ne voyait plus du tout ce qu'on tapait. Il garde donc sa zone, avec le nom du champ.
                    outAttributes.imeOptions = formImeOptions(outAttributes.imeOptions, keepImeTextArea, last)
                    return ic
                }
            })
        },
    ) { content() }
}

/**
 * « Modifier » une playlist locale (fichier M3U) : nom de la source, et « Choisir un autre fichier… » qui relit un fichier
 * dans la MÊME source (chaînes connues, favoris et historique gardés).
 */
@Composable
fun M3uLocalEditDialog(initial: com.ultratv.tv.nativeapp.data.repo.SourceEdit.Prefill, onDismiss: () -> Unit, onPickFile: () -> Unit, onSubmit: (name: String) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    val S = LocalStrings.current
    val D = LocalDs.current
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    AddProviderDialog(
        title = "M3U",
        subtitle = D.sourceEditTitle,
        icon = Icons.List,
        onDismiss = onDismiss,
        onSubmit = { onSubmit(name) },
        canSubmit = true,
        submitLabel = D.sourceEditSave,
    ) {
        FormField(S.fieldNameOptional, name, { name = it }, placeholder = D.formNamePh, autoFocus = true, last = true, testTag = "field-name")
        if (initial.url.isNotBlank()) Text(initial.url, fontFamily = Manrope, fontSize = if (touch) 12.sp else 20.spx, color = Ux.Text3, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        FocusSurface(onClick = onPickFile, shape = RoundedCornerShape(if (touch) 12.dp else 14.design), bg = Ux.Surface2, modifier = Modifier.fillMaxWidth().testTag("edit-pick-file")) { f ->
            Box(Modifier.fillMaxWidth().padding(vertical = if (touch) 10.dp else 14.design), contentAlignment = Alignment.Center) {
                Text(D.sourceEditPickFile, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = if (touch) 14.sp else 20.spx,
                    color = if (f) Ux.TextOnLight else Ux.Text, maxLines = 1)
            }
        }
    }
}

/**
 * Confirmation avant d'enregistrer une source modifiée qui pointe vers un AUTRE fournisseur : son catalogue remplacera
 * l'actuel (la garde anti-effacement s'applique toujours à la synchro). Focus initial sur « Annuler » : un OK machinal
 * ne remplace rien.
 */
@Composable
fun ReplaceCatalogDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val D = LocalDs.current
    val S = LocalStrings.current
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { repeat(10) { if (runCatching { cancelFocus.requestFocus() }.isSuccess) return@LaunchedEffect; kotlinx.coroutines.delay(50) } }
    ModalFocusScope(onBack = onDismiss, modifier = Modifier.background(Ux.Scrim)) {
        Column(
            Modifier.widthIn(max = if (touch) 420.dp else 820.design).clip(RoundedCornerShape(28.design)).background(Ux.SurfaceDeep).padding(if (touch) 20.dp else 40.design).testTag("replace-catalog"),
            verticalArrangement = Arrangement.spacedBy(if (touch) 12.dp else 20.design),
        ) {
            Text(D.sourceEditReplaceTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = if (touch) 20.sp else 34.spx, maxLines = 2)
            Text(D.sourceEditReplaceBody, color = Ux.Text2, fontFamily = Manrope, fontSize = if (touch) 14.sp else 24.spx, maxLines = 6)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (touch) 8.dp else 16.design)) {
                for ((confirm, label) in listOf(false to S.cancel, true to D.sourceEditReplaceConfirm)) {
                    FocusSurface(
                        onClick = { if (confirm) onConfirm() else onDismiss() },
                        shape = RoundedCornerShape(if (touch) 12.dp else 16.design), bg = if (confirm) Ux.Cta else Ux.Surface2,
                        modifier = Modifier.weight(1f).then(if (confirm) Modifier.testTag("replace-confirm") else Modifier.focusRequester(cancelFocus).testTag("replace-cancel")),
                    ) { f ->
                        Box(Modifier.fillMaxWidth().padding(vertical = if (touch) 12.dp else 18.design), contentAlignment = Alignment.Center) {
                            Text(label, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = if (touch) 15.sp else 24.spx,
                                color = if (f || confirm) Ux.TextOnLight else Ux.Text, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
