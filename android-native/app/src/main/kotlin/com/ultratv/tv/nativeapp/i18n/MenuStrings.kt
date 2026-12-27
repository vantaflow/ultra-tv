package com.ultratv.tv.nativeapp.i18n

import com.ultratv.tv.nativeapp.R

// Menu latéral personnalisable et catégories du Direct en colonne (tablette), #347.
val DesignStrings.menuItemsTitle get() = tx(R.string.menu_items_title)
val DesignStrings.menuItemsHint get() = tx(R.string.menu_items_hint)
// Une ligne par chaîne dans le Direct.
val DesignStrings.groupVariants get() = tx(R.string.group_variants)
val DesignStrings.groupVariantsHint get() = tx(R.string.group_variants_hint)
val DesignStrings.liveCatsSide get() = tx(R.string.live_cats_side)
val DesignStrings.liveCatsSideHint get() = tx(R.string.live_cats_side_hint)

// Étendue du guide, #341.
val DesignStrings.guideSpanTitle get() = tx(R.string.guide_span)
val DesignStrings.guideSpanHint get() = tx(R.string.guide_span_hint)
fun DesignStrings.guideSpanName(s: com.ultratv.tv.nativeapp.data.repo.GuideSpan) = if (s == com.ultratv.tv.nativeapp.data.repo.GuideSpan.NORMAL) tx(R.string.guide_span_normal) else tx(R.string.guide_span_days, s.aheadDays)
