package com.vlsm.planner.ui.theme

import androidx.compose.ui.graphics.Color

// Palette « bleu nuit / cyan technologique » ------------------------------
val Navy10 = Color(0xFF001B33)   // fond le plus sombre (thème sombre)
val Navy20 = Color(0xFF0D1B2A)  // surfaces sombres
val Navy30 = Color(0xFF16233A)  // cartes en thème sombre
val Navy40 = Color(0xFF1E3048)  // surélevé sombre
val Cyan40 = Color(0xFF00B0CC)  // accent principal
val Cyan60 = Color(0xFF0097B2)  // accent appuyé (état enfoncé)
val Cyan80 = Color(0xFF7DE7F6)  // accent en thème sombre
val BlueGrey95 = Color(0xFFF4F7FA) // fond clair

// Palette tertiaire « corail » : contraste chaleureux pour les dégradés. ---
val Coral30 = Color(0xFF8C3617)   // corail profond (conteneurs sombres)
val Coral40 = Color(0xFFE2542C)  // accent secondaire clair
val Coral80 = Color(0xFFFFB59B)  // accent secondaire sombre

// Dégradés signature -------------------------------------------------------
val HeroGradientLight = listOf(Cyan40, Color(0xFF35577D))     // cyan → bleu
val HeroGradientDark = listOf(Color(0xFF0090A8), Navy20)       // cyan sombre → nuit
val GaugeGradient = listOf(Cyan40, Coral40)                     // jauge d'efficacité
val FabGradient = listOf(Cyan40, Color(0xFF1E88B8))            // bouton Calculer

// Accents sémantiques -----------------------------------------------------
val SuccessGreen = Color(0xFF2E9E4F)   // efficacité élevée
val SuccessGreenDark = Color(0xFF81D48F)
val WarningOrange = Color(0xFFE65100) // efficacité moyenne / gaspillage
val WarningOrangeDark = Color(0xFFFFB74D)
val AlertRed = Color(0xFFC62828)       // dépassement de capacité
val AlertRedDark = Color(0xFFFF8A80)
