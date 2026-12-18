package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// bery pure-black cobalt & cyan identity (zero gold/amber!)
val VoidBlack = Color(0xFF000000)
val ObsidianSurface = Color(0xFF090C10)
val CharcoalElevated = Color(0xFF10151D)
val SlateHighlight = Color(0xFF161D28)
val HairlineBorder = Color(0xFF1F2836)
val SubtleDivider = Color(0xFF121821)

// Electric Cobalt Blue & Ice Cyan accents (replaces old gold palette completely)
val ArqAmber = Color(0xFF2F81F7)          // primary cobalt blue action accent
val ArqAmberBright = Color(0xFF58A6FF)    // bright sky blue highlights
val ArqAmberContainer = Color(0xFF0C2240) // deep cobalt container

// Luminous Cyan / Azure secondary lotus accents
val ArqAzure = Color(0xFF38BDF8)
val ArqAzureLight = Color(0xFF7DD3FC)
val ArqAzureMid = Color(0xFF2563EB)
val ArqAzureDeep = Color(0xFF0B2F65)
val ArqAzureContainer = Color(0xFF08243A)

// Classic poster green & status colors
val GreentextLime = Color(0xFF56C271)
val GreentextBright = Color(0xFF7CE095)
val FlameOrange = Color(0xFFFF5A1F)      // used ONLY on active Flame reaction icon
val FireCoral = Color(0xFFEF5350)        // danger / destructive
val FireCoralContainer = Color(0xFF2B1112)
val DangerRed = Color(0xFFFF5252)

// Neutral typography hierarchy on pure black
val TextPrimary = Color(0xFFE6EDF3)
val TextBright = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA0AEC0)
val TextMuted = Color(0xFF64748B)
val TextDim = Color(0xFF475569)

// Compatibility aliases mapped cleanly to cobalt/black tokens
val AshGray = TextSecondary
val MutedSlate = TextMuted
val SubtleBorder = HairlineBorder
val SoftBorder = Color(0xFF263244)
val GreentextGreen = GreentextLime
val BrandOrange = ArqAmber
val LinkBlue = ArqAzureLight
val AdminRed = FireCoral
val CrimsonError = FireCoral
val AmberHighlight = ArqAmberBright
val PanelDark = ObsidianSurface
val CardDark = CharcoalElevated
val ElevatedDark = SlateHighlight
val BorderDark = HairlineBorder
val TextBrightAlias = TextPrimary
val OpAmber = ArqAmberBright
val QuoteCoral = FireCoral
val SpoilerHiddenBg = SlateHighlight
val SteelBlue = ArqAzureLight
