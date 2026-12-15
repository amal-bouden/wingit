package com.example.gestionbudget.ui.theme

import androidx.compose.ui.graphics.Color

// Palette: Pantone 15-3530 Lavender Lily (lilac) + 12-0313 Seafoam Green (sage),
// warmed with terracotta, honey and cream, and pushed for contrast.

// ---- Dark mode: "lavender at night" ----
val Plum = Color(0xFF1A1418)          // background: warm aubergine-espresso, never cold black
val Petal = Color(0xFFFBF3EA)         // main text on dark: warm cream
val PetalMuted = Color(0xC7FBF3EA)    // secondary text (78% opacity: passes contrast on glass)
val Lavender = Color(0xFFC8A8E6)      // true lilac, bright enough to pop on dark
val Seafoam = Color(0xFFB9CC9E)       // true sage (Seafoam Green, a touch deeper)
val Rose = Color(0xFFF2A585)          // warm terracotta-peach for spending
val PlumInk = Color(0xFF21141F)       // text ON lavender/sage buttons (pale accents need dark text)

// ---- Light mode: "matcha latte on paper" ----
val Paper = Color(0xFFF8F0E4)         // warm cream paper
val Aubergine = Color(0xFF2A1A24)     // main text on light
val AubergineMuted = Color(0xCC2A1A24) // 80%: the old 70% was too faint on the pale glass
val LavenderDeep = Color(0xFF9A78BE)  // lilac, only slightly deeper than dark mode so it stays lilac
val SageDeep = Color(0xFF86A26B)     // sage, not olive
val RoseDeep = Color(0xFFC96F58)

// ---- Shared extras (charts, mascot glows) ----
val Matcha = Color(0xFFB7C25A)
val Clay = Color(0xFFE8B472)
val Blush = Color(0xFFE58FB0)
