package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Earthy Green Palette (soft, calm, accessible WCAG AA)
val DeepSlateBg = Color(0xFF2F3E46)          // Background
val PineSurface = Color(0xFF354F52)          // Surface / Cards
val PineSurfaceElevated = Color(0xFF3D5A5D)  // Soft elevated card
val SageContainer = Color(0xFF52796F)        // SurfaceVariant / Chips
val SagePrimary = Color(0xFF84A98C)          // Primary CTA / Highlights
val SagePrimaryDim = Color(0xFF425E56)       // Soft container tint
val DarkInk = Color(0xFF1B262C)              // OnPrimary dark ink for contrast

val MistTextPrimary = Color(0xFFF2F5F3)      // OnBackground / primary text
val MistTextSecondary = Color(0xFFCAD2C5)    // Secondary text / transitions
val MistTextMuted = Color(0xFF9BA8A0)        // Subtle metadata labels

val SoftOutline = Color(0xFF52796F)          // Hairline border
val SoftOutlineSubtle = Color(0xFF425B5E)    // Card divider / inner ring

// Phase Semantic Colors (Earthy Green harmonized)
val PhaseWarmup = Color(0xFFD8B878)          // Warm sand amber
val PhaseWork = SagePrimary                  // #84A98C
val PhaseWorkEffort = Color(0xFFE29578)      // Soft warm terracotta for intense effort
val PhaseRest = SageContainer                // #52796F
val PhaseRecovery = Color(0xFF6B9E94)        // Soft river teal
val PhaseTransition = MistTextSecondary      // #CAD2C5
val PhaseCooldown = Color(0xFF9CB4C0)        // Calm slate mist
val PhasePaused = MistTextSecondary          // #CAD2C5
val PhaseCompleted = SagePrimary             // #84A98C
val DangerSoft = Color(0xFFE29578)           // Warm terracotta alert
val DangerSoftBg = Color(0xFF473733)         // Soft terracotta container
