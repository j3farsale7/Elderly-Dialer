package com.example.elderlydialer.ui.theme

import androidx.compose.ui.graphics.Color

// A calm, warm, high-contrast palette. Deep teal reads as "phone / trustworthy" and stays
// clearly distinct from the call-green and hang-up-red that carry meaning on their own.

// Light
val Teal700 = Color(0xFF0B6B5A)
val Teal100 = Color(0xFFC9EDE3)
val Teal900 = Color(0xFF00382E)
val WarmBackground = Color(0xFFF6F3EE)
val WarmSurface = Color(0xFFFFFFFF)
val WarmSurfaceVariant = Color(0xFFEAE5DD)
val WarmOnSurface = Color(0xFF1B1C1A)
val WarmOnSurfaceVariant = Color(0xFF45483F)
val WarmOutline = Color(0xFF75786F)
val WarmOutlineVariant = Color(0xFFD3CEC4)

// Dark
val Teal300 = Color(0xFF72D7BD)
val Teal800 = Color(0xFF005244)
val Teal50 = Color(0xFFA6F2DD)
val NightBackground = Color(0xFF101413)
val NightSurface = Color(0xFF171C1A)
val NightSurfaceVariant = Color(0xFF27302D)
val NightOnSurface = Color(0xFFE6EBE8)
val NightOnSurfaceVariant = Color(0xFFBFC8C4)
val NightOutline = Color(0xFF89938F)
val NightOutlineVariant = Color(0xFF3B4542)

// Semantic: these never change with the theme so their meaning is always the same.
val AnswerGreen = Color(0xFF1E8E3E)
val DeclineRed = Color(0xFFD93025)
val MissedRed = Color(0xFFD93025)
val Sim1Color = Color(0xFF1A73E8)
val Sim2Color = Color(0xFFE37400)

/**
 * Background colours for contacts without a photo. Picked per contact (stable), so a person
 * always has the same colour – recognisable without reading the name.
 */
val ContactTileColors = listOf(
    Color(0xFF2E7D6B), Color(0xFF3D5A98), Color(0xFF8E4585), Color(0xFFB0532C),
    Color(0xFF5B7F2B), Color(0xFF2B7A9E), Color(0xFF9A6B12), Color(0xFF6A4FA3)
)
