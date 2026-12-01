package com.ultratv.tv.nativeapp.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.data.repo.VersionQuality
import com.ultratv.tv.nativeapp.data.versions.VersionLogic
import com.ultratv.tv.nativeapp.data.versions.VersionOption
import com.ultratv.tv.nativeapp.data.versions.VersionSet
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.versionAllChip
import com.ultratv.tv.nativeapp.i18n.versionChipSelected
import com.ultratv.tv.nativeapp.i18n.versionPanelCount
import com.ultratv.tv.nativeapp.i18n.versionPanelHint
import com.ultratv.tv.nativeapp.i18n.versionPanelTitle
import com.ultratv.tv.nativeapp.i18n.versionQualityUnknown
import com.ultratv.tv.nativeapp.i18n.versionSeen
import com.ultratv.tv.nativeapp.i18n.versionsTitle
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.common.langLabel
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.mobile.LocalTouch
import kotlinx.coroutines.delay

/*
 * Versions d'un titre : rangée « Version · N disponibles » et panneau « Toutes les versions », communs aux fiches film et série.
 * La logique du choix est dans [VersionLogic] (testée à part) ; l'écran parent fournit les versions ([buildVersionsUi]) et réagit au
 * choix. Rien n'est inventé : une qualité ou une langue inconnue n'est pas affichée comme connue (« Qualité inconnue », langue omise).
 * Cotes en px de maquette 1920 × 1080 sur TV (`design` / `spx`) ; en tactile, tailles ordinaires.
 */

/** Une version prête à afficher (textes déjà traduits). */
@Immutable
class VersionUi(
    val remoteId: String,
    /** « 4K », « Full HD », « HD », « Qualité inconnue »… */
    val quality: String,
    /** « Français · Films 4K » : langue connue, puis nom de la catégorie ; jamais inventé. */
    val detail: String,
    /** « 5.1 » si annoncé. */
    val audio: String?,
    /** « Vu à 40 % » si commencée. */
    val seen: String?,
    /** Durée (« 1 h 58 ») si connue et pas commencée. */
    val duration: String?,
    /** Qualité courte pour l'en-tête et le compteur d'épisodes (« 4K », « FHD »), null si inconnue. */
    val badge: String?,
    /** Détail court quand la puce est étroite : la langue seule (sans la catégorie), null s'il n'y en a pas de plus court. */
    val detailShort: String? = null,
)

/** Versions d'un titre pour l'écran : puces visibles, toutes les lignes du panneau et la version choisie. */
@Immutable
class VersionsUi(
    val chips: List<VersionUi>,
    val all: List<VersionUi>,
    val selectedRemoteId: String,
    val showAllChip: Boolean,
) {
    val count: Int get() = all.size
    val selected: VersionUi? get() = all.firstOrNull { it.remoteId == selectedRemoteId }
}

/** Pastille de qualité courte d'une version : « 4K », « FHD »… */
private fun badgeOf(o: VersionOption): String? = when (o.quality) {
    VersionQuality.UHD8K -> "8K"
    VersionQuality.UHD4K -> "4K"
    VersionQuality.FHD -> "FHD"
    VersionQuality.HD -> "HD"
    VersionQuality.SD -> "SD"
    VersionQuality.UNKNOWN -> null
}

/**
 * Construit l'affichage des versions ; null s'il n'y a qu'une seule copie (aucune rangée de versions).
 * [hourUnit] / [minUnit] : unités de durée de la langue (« h », « min »).
 */
fun buildVersionsUi(set: VersionSet?, D: DesignStrings, hourUnit: String, minUnit: String, slots: Int = VersionLogic.FILM_SLOTS): VersionsUi? {
    if (set == null || set.isSingle) return null
    fun ui(o: VersionOption): VersionUi {
        val lang = if (o.lang.isBlank()) null else langLabel(o.lang, D)
        return VersionUi(
            remoteId = o.remoteId,
            quality = o.quality.label ?: D.versionQualityUnknown,
            // Nom de catégorie lisible : sans lettres décoratives (« ⁴ᴷ ³⁸⁴⁰ᴾ ») ni symboles des fournisseurs.
            detail = listOfNotNull(lang, o.categoryName?.let(TitleCleaner::stripDecorations)?.takeIf { it.isNotBlank() }).joinToString(" · "),
            audio = o.audio,
            seen = o.seenPercent?.let { D.versionSeen(it) },
            duration = if (o.started) null else o.runtimeMin?.let { m -> if (m >= 60) "${m / 60} $hourUnit ${String.format(java.util.Locale.ROOT, "%02d", m % 60)}" else "$m $minUnit" },
            badge = badgeOf(o),
            detailShort = lang?.takeIf { o.categoryName != null && it.isNotBlank() },
        )
    }
    val selectedId = set.selected.remoteId
    return VersionsUi(
        chips = VersionLogic.chips(set.options, selectedId, slots).map(::ui),
        all = VersionLogic.displayOrder(set.options).map(::ui),
        selectedRemoteId = selectedId,
        showAllChip = VersionLogic.showAllChip(set.options.size, slots),
    )
}

/** Cote de maquette → dp : demi-valeur sur TV (interface 1920 × 1080), tailles ordinaires en tactile. */
private val Int.vd: Dp @Composable get() = if (LocalTouch.current) (this / 2.4f).dp else this.design

/** Cote de maquette → sp : idem. */
private val Int.vs: TextUnit @Composable get() = if (LocalTouch.current) (this / 2.2f).sp else this.spx

/** Identifiant de la puce « Toutes (N) › » pour [VersionGroup]. */
internal const val ALL_CHIP = "\u0000all"

/**
 * Groupe « Version · N disponibles » : libellé puis rangée de puces. Une coche d'accent marque la version choisie. OK sur une
 * puce la choisit ; « Toutes (N) › » (au-delà des emplacements) ouvre le panneau. [note] : ligne sous la rangée (fiche série).
 * Rien n'est composé s'il n'y a qu'une version : l'appelant passe `null`.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VersionGroup(
    v: VersionsUi, onSelect: (String) -> Unit, onOpenAll: () -> Unit, modifier: Modifier = Modifier,
    note: String? = null, chipMaxWidth: Dp = 460.vd,
) {
    val D = LocalDs.current
    Column(modifier.testTag("dt-versions"), verticalArrangement = Arrangement.spacedBy(10.vd)) {
        Text(D.versionsTitle(v.count), color = Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 18.vs, maxLines = 1, softWrap = false)
        // Une seule rangée sur TV (jamais de retour à la ligne : une puce passait sous l'écran) ; le nombre de puces est réglé par
        // [buildVersionsUi] (emplacements), leur largeur par [chipMaxWidth]. En tactile, la rangée passe à la ligne.
        val content: @Composable () -> Unit = {
            for (c in v.chips) androidx.compose.runtime.key(c.remoteId) {
                VersionChip(c, selected = c.remoteId == v.selectedRemoteId, onClick = { onSelect(c.remoteId) }, maxWidth = chipMaxWidth)
            }
            if (v.showAllChip) AllVersionsChip(D.versionAllChip(v.count), onOpenAll)
        }
        if (LocalTouch.current) FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        else Row(Modifier.focusGroup(), horizontalArrangement = Arrangement.spacedBy(14.design)) { content() }
        if (note != null) Text(note, color = Ux.Text3, fontFamily = Manrope, fontSize = 16.vs, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Puce de version : coche (si choisie), qualité (Manrope gras) et détail (langue · catégorie). */
@Composable
private fun VersionChip(c: VersionUi, selected: Boolean, onClick: () -> Unit, maxWidth: Dp) {
    val D = LocalDs.current
    val desc = listOfNotNull(c.quality, c.detail.takeIf { it.isNotBlank() }, if (selected) D.versionChipSelected else null).joinToString(", ")
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(16.vd), bg = if (selected) Ux.Surface2 else Ux.Surface, focusedScale = 1.04f, ringWidth = 4.design,
        modifier = Modifier.heightIn(min = 64.vd).testTag("dt-version-${c.remoteId}").semantics { contentDescription = desc; this.selected = selected },
    ) { f ->
        Row(
            Modifier.padding(horizontal = 20.vd, vertical = 8.vd).widthIn(max = maxWidth),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.vd),
        ) {
            if (selected) DIcon(Icons.Check, 22.vd, if (f) Ux.TextOnLight else Ux.AccentInk, strokeWidth = 2.6f, modifier = Modifier.testTag("dt-version-check-${c.remoteId}"))
            // Place disponible pour le texte : la puce moins la coche. Un détail coupé (« Multilingue · AMAZ… ») est remplacé par
            // sa version courte (la langue seule) quand elle tient ; sinon « … ».
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val density = androidx.compose.ui.platform.LocalDensity.current
            val dStyle = TextStyle(fontFamily = Manrope, fontSize = 16.vs, fontWeight = FontWeight.Medium)
            val avail = with(density) { maxWidth.toPx() - (if (selected) (22.vd + 12.vd).toPx() else 0f) }
            val detail = remember(c, selected, maxWidth, density, dStyle) {
                chipDetail(c) { measurer.measure(it, dStyle, softWrap = false, maxLines = 1).size.width <= avail }
            }
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.Center) {
                Text(c.quality, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 21.vs, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                if (detail.isNotBlank()) Text(detail, color = if (f) Ux.OnFocus2 else Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 16.vs, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Détail d'une puce : le libellé complet s'il tient ([fits] le mesure), sinon la version courte quand elle existe et tient, sinon le complet (coupé par « … »). */
internal fun chipDetail(c: VersionUi, fits: (String) -> Boolean): String =
    if (fits(c.detail)) c.detail else c.detailShort?.takeIf(fits) ?: c.detail

/** Puce « Toutes (N) › » : ouvre le panneau. */
@Composable
private fun AllVersionsChip(label: String, onClick: () -> Unit) {
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(16.vd), bg = Ux.Surface, focusedScale = 1.04f, ringWidth = 4.design,
        modifier = Modifier.heightIn(min = 64.vd).testTag("dt-version-all"),
    ) { f ->
        Box(Modifier.heightIn(min = 64.vd).padding(horizontal = 22.vd), contentAlignment = Alignment.Center) {
            Text(label, color = if (f) Ux.TextOnLight else Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 19.vs, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * Panneau « Toutes les versions » : posé PAR-DESSUS la fiche (voile), à droite sur toute la hauteur. OK choisit la version et ferme ;
 * Retour ferme. Le focus est piégé dans le panneau ([ModalFocusScope]) et commence sur la version choisie.
 */
@Composable
internal fun VersionPanel(v: VersionsUi, titleLine: String, seriesNoun: Boolean, onPick: (String) -> Unit, onClose: () -> Unit) {
    val D = LocalDs.current
    val touch = LocalTouch.current
    ModalFocusScope(onBack = onClose, modifier = Modifier.background(Ux.Scrim).testTag("dt-versions-panel"), contentAlignment = Alignment.CenterEnd) {
        Column(
            (if (touch) Modifier.fillMaxSize() else Modifier.fillMaxHeight().width(640.design)).background(Ux.Rail).border(1.design, Ux.Surface2)
                .padding(horizontal = if (touch) 20.dp else 56.design, vertical = if (touch) 24.dp else 54.design),
            verticalArrangement = Arrangement.spacedBy(10.vd),
        ) {
            Text(titleLine, color = Ux.Text2, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 20.vs, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(D.versionPanelTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 38.vs, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(D.versionPanelCount(v.count, seriesNoun), color = Ux.Text3, fontFamily = Manrope, fontSize = 20.vs, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val listState = rememberLazyListState()
            val selectedIdx = remember(v) { v.all.indexOfFirst { it.remoteId == v.selectedRemoteId }.coerceAtLeast(0) }
            val reqs = remember(v) { v.all.associate { it.remoteId to FocusRequester() } }
            // Le focus commence sur la version choisie : liste amenée à elle, puis demande dès que la ligne est attachée.
            LaunchedEffect(v.selectedRemoteId) {
                withFrameNanos { }
                listState.scrollToItem(selectedIdx)
                repeat(15) {
                    withFrameNanos { }
                    if (runCatching { reqs[v.selectedRemoteId]?.requestFocus() }.getOrNull() == true) return@LaunchedEffect
                    delay(40)
                }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(top = 10.vd), state = listState,
                verticalArrangement = Arrangement.spacedBy(10.vd), contentPadding = PaddingValues(vertical = 12.vd, horizontal = 8.vd),
            ) {
                itemsIndexed(v.all, key = { _, r -> r.remoteId }) { _, r ->
                    PanelRow(r, selected = r.remoteId == v.selectedRemoteId, onClick = { onPick(r.remoteId) }, modifier = Modifier.focusRequester(reqs.getValue(r.remoteId)))
                }
            }
            Text(D.versionPanelHint(seriesNoun), color = Ux.Text3, fontFamily = Manrope, fontSize = 18.vs, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Ligne du panneau : coche, qualité + pastille 5.1, détail ; à droite « Vu à 40 % » (accent) ou la durée. */
@Composable
private fun PanelRow(r: VersionUi, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val D = LocalDs.current
    val desc = listOfNotNull(r.quality, r.detail.takeIf { it.isNotBlank() }, r.seen ?: r.duration, if (selected) D.versionChipSelected else null).joinToString(", ")
    FocusSurface(
        onClick = onClick, shape = RoundedCornerShape(18.vd), bg = if (selected) Ux.Surface2 else Ux.Surface, focusedScale = 1.02f, ringWidth = 4.design,
        modifier = modifier.fillMaxWidth().heightIn(min = 96.vd).testTag("dt-panel-row-${r.remoteId}").semantics { contentDescription = desc; this.selected = selected },
    ) { f ->
        Row(Modifier.fillMaxWidth().heightIn(min = 96.vd).padding(horizontal = 24.vd), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.vd)) {
            Box(Modifier.size(22.vd)) { if (selected) DIcon(Icons.Check, 22.vd, if (f) Ux.TextOnLight else Ux.AccentInk, strokeWidth = 2.6f) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.vd)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.vd)) {
                    Text(r.quality, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 24.vs, maxLines = 1, softWrap = false)
                    if (r.audio != null) Box(Modifier.clip(RoundedCornerShape(8.vd)).background(if (f) Ux.TextOnLight.copy(alpha = 0.12f) else Ux.Surface2).padding(horizontal = 10.vd, vertical = 2.vd)) {
                        Text(r.audio, color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.vs, maxLines = 1, softWrap = false)
                    }
                }
                if (r.detail.isNotBlank()) Text(r.detail, color = if (f) Ux.OnFocus2 else Ux.Text2, fontFamily = Manrope, fontSize = 19.vs, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (r.seen != null) Text(r.seen, color = if (f) Ux.TextOnLight else Ux.AccentInk, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 19.vs, maxLines = 1, softWrap = false)
            else if (r.duration != null) Text(r.duration, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = 19.vs, maxLines = 1, softWrap = false)
        }
    }
}
