package com.ridev.cbtmanager.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ─── Brand Colors ─────────────────────────────────────────────────────────────
val Emerald    = Color(0xFF00D4AA)
val EmeraldDim = Color(0xFF00A882)
val EmeraldBg  = Color(0xFF003D30)

val SurfaceDark  = Color(0xFF0D0D0D)
val Surface1     = Color(0xFF141414)
val Surface2     = Color(0xFF1C1C1C)
val Surface3     = Color(0xFF242424)
val Surface4     = Color(0xFF2C2C2C)

val OnSurface    = Color(0xFFE8E8E8)
val OnSurfaceMid = Color(0xFF9A9A9A)
val OnSurfaceDim = Color(0xFF5A5A5A)

val Amber   = Color(0xFFFFB300)
val RedErr  = Color(0xFFFF4D4D)
val BluAcc  = Color(0xFF4D94FF)

private val DarkColorScheme = darkColorScheme(
    primary          = Emerald,
    onPrimary        = Color(0xFF002018),
    primaryContainer = EmeraldBg,
    onPrimaryContainer = Emerald,
    secondary        = Amber,
    onSecondary      = Color(0xFF1A1000),
    background       = SurfaceDark,
    onBackground     = OnSurface,
    surface          = Surface1,
    onSurface        = OnSurface,
    surfaceVariant   = Surface2,
    onSurfaceVariant = OnSurfaceMid,
    outline          = Surface4,
    error            = RedErr,
    onError          = Color(0xFF1A0000),
)

@Composable
fun CbtManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = CbtTypography,
        content     = content
    )
}
