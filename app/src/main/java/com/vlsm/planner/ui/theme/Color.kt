package com.vlsm.planner.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Design tokens — « glass » identity (calibrated values, do not tweak ratios)
// ---------------------------------------------------------------------------

// Brand accents -------------------------------------------------------------
val Violet = Color(0xFF8B5CF6)      // primary (dark mode)
val VioletDeep = Color(0xFF6D28D9)  // primary (light mode, deepened for contrast)
val Blue = Color(0xFF4F8CFF)        // secondary
val BlueDeep = Color(0xFF2F6BFF)    // secondary (light mode)
val Cyan = Color(0xFF22D3EE)        // tertiary
val CyanDeep = Color(0xFF0891B2)    // tertiary (light mode)
val VioletAlt = Color(0xFF7C5CFF)   // aurora blob n°4
val Teal = Color(0xFF2DD4BF)        // aurora blob n°5

// Semantic ------------------------------------------------------------------
val Success = Color(0xFF34D399)
val SuccessDeep = Color(0xFF059669)
val Error = Color(0xFFFB7185)
val ErrorDeep = Color(0xFFE11D48)
val Hint = Color(0xFFFBBF24)
val HintDeep = Color(0xFFD97706)

// Text ----------------------------------------------------------------------
val TextPrimaryDark = Color(0xFFFFFFFF)  // on dark glass
val TextSecondaryDark = Color(0xFFA8B3CF)
val TextPrimaryLight = Color(0xFF171C2E) // on light glass
val TextSecondaryLight = Color(0xFF4A5578)

// Backgrounds & surfaces ----------------------------------------------------
// dark: vertical gradient #0B1020 -> #151B32, surface #1A2138, variant #222B47, border #39415F
val BgDarkTop = Color(0xFF0B1020)
val BgDarkBottom = Color(0xFF151B32)
val SurfaceDark = Color(0xFF1A2138)
val SurfaceVariantDark = Color(0xFF222B47)
val BorderDark = Color(0xFF39415F)

// light: vertical gradient #EEF2FB -> #E3EAF8, surface #F4F7FE, variant #E1E7F6, border #B4BEDE
val BgLightTop = Color(0xFFEEF2FB)
val BgLightBottom = Color(0xFFE3EAF8)
val SurfaceLight = Color(0xFFF4F7FE)
val SurfaceVariantLight = Color(0xFFE1E7F6)
val BorderLight = Color(0xFFB4BEDE)

// Aurora blob palette (dark) ------------------------------------------------
val AuroraViolet = Color(0xFF8B5CF6)
val AuroraBlue = Color(0xFF4F8CFF)
val AuroraCyan = Color(0xFF22D3EE)
val AuroraVioletAlt = Color(0xFF7C5CFF)
val AuroraTeal = Color(0xFF2DD4BF)

// Aurora blob palette (light, pastel) ---------------------------------------
val AuroraVioletPastel = Color(0xFFB9A7FF)
val AuroraBluePastel = Color(0xFF9EC1FF)
val AuroraCyanPastel = Color(0xFF8EE9F5)
val AuroraVioletAltPastel = Color(0xFFC9B8FF)
val AuroraTealPastel = Color(0xFFA8E8DD)

// Gradients kept from the original identity (efficiency gauge, FAB) ---------
val GaugeGradient = listOf(Violet, Cyan)          // efficiency arc
val FabGradient = listOf(Violet, Color(0xFF7C3AED)) // hero action
