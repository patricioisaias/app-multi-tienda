package com.example.multitienda.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Tokens centralizados del sistema de diseño BexAI MultiTienda.
 * Garantiza coherencia en espaciados, radios de esquina y tamaños táctiles
 * en todas las pantallas y perfiles de usuario.
 */
object BexSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val section = 28.dp
}

object BexShapes {
    val small = RoundedCornerShape(10.dp)
    val medium = RoundedCornerShape(14.dp)
    val large = RoundedCornerShape(18.dp)
    val pill = RoundedCornerShape(50)
}

object BexDimensions {
    val buttonHeight = 52.dp
    val minTouchTarget = 48.dp
    val iconSm = 18.dp
    val iconMd = 22.dp
    val iconLg = 28.dp
    val cardBorderWidth = 1.dp
}
