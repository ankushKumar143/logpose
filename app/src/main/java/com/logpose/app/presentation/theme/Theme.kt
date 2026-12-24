package com.logpose.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Cream = Color(0xFFF5F0DF)
val Ivory = Color(0xFFFFF9ED)
val Sage = Color(0xFF9BB893)
val Leaf = Color(0xFF67966D)
val Moss = Color(0xFF4F8059)
val Woodland = Color(0xFF354B3A)
val Paper = Color(0xFFD5C291)
val Brown = Color(0xFF493B2E)
val Peach = Color(0xFFE2A087)
val TerracottaInk = Color(0xFF823222)
val Blue = Color(0xFFB3D7E1)
val Sun = Color(0xFFF2CF78)

private val Palette = lightColorScheme(
    primary = Woodland, onPrimary = Ivory,
    primaryContainer = Color(0xFFD4E2CB), onPrimaryContainer = Color(0xFF293B2B),
    secondary = Moss, onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E8D3), onSecondaryContainer = Color(0xFF294D31),
    tertiary = Blue, background = Cream, onBackground = Brown,
    surface = Ivory, onSurface = Brown, surfaceVariant = Color(0xFFE9DFC3),
    onSurfaceVariant = Color(0xFF5B4B3C), outline = Color(0xFFAD9560),
    outlineVariant = Paper, error = TerracottaInk
)

@Composable
fun LogPoseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Palette, typography = Typography(), content = content)
}
