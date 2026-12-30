package com.marginalreader.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

// Palette lifted from marginalrevolution.com's stylesheet.
val MrGreen = Color(0xFF00C79F)      // navbar / brand green
val MrGreenSoft = Color(0xFF3BC8A4)  // buttons, hovers, blockquote border
val MrGreenDark = Color(0xFF00543F)
val MrLinkBlue = Color(0xFF0039D8)   // default link color
val MrLinkBlueDark = Color(0xFF8FA8FF)
val MrPaper = Color(0xFFFFFFFF)
val MrInk = Color(0xFF111111)
val MrGray = Color(0xFF777777)
val MrBorder = Color(0xFFCCCCCC)

private val LightColors = lightColorScheme(
    primary = MrGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F5EE),
    onPrimaryContainer = MrGreenDark,
    secondary = MrGreenSoft,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F4EF),
    onSecondaryContainer = MrGreenDark,
    tertiary = MrLinkBlue,
    background = MrPaper,
    onBackground = MrInk,
    surface = MrPaper,
    onSurface = MrInk,
    surfaceVariant = Color(0xFFF2F2F2),
    onSurfaceVariant = MrGray,
    outline = MrBorder,
    outlineVariant = Color(0xFFE7E7E7),
)

private val DarkColors = darkColorScheme(
    primary = MrGreen,
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF0A4A3A),
    onPrimaryContainer = Color(0xFFB4EDE0),
    secondary = MrGreenSoft,
    onSecondary = Color(0xFF00382C),
    secondaryContainer = Color(0xFF16352D),
    onSecondaryContainer = Color(0xFFB4EDE0),
    tertiary = MrLinkBlueDark,
    background = Color(0xFF101312),
    onBackground = Color(0xFFE8E6E1),
    surface = Color(0xFF101312),
    onSurface = Color(0xFFE8E6E1),
    surfaceVariant = Color(0xFF1C201E),
    onSurfaceVariant = Color(0xFFA9AFAB),
    outline = Color(0xFF3A3F3D),
    outlineVariant = Color(0xFF2A2F2D),
)

// Headings in Roboto Flex, everything else in Open Sans; Merriweather is applied
// directly by HtmlContent for post body text, mirroring the site's `.hentry p` rule.
private val MrTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontFamily = RobotoFlex),
        headlineLarge = base.headlineLarge.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = OpenSans),
        bodyMedium = base.bodyMedium.copy(fontFamily = OpenSans),
        bodySmall = base.bodySmall.copy(fontFamily = OpenSans),
        labelLarge = base.labelLarge.copy(fontFamily = RobotoFlex),
        labelMedium = base.labelMedium.copy(fontFamily = RobotoFlex),
        labelSmall = base.labelSmall.copy(fontFamily = RobotoFlex),
    )
}

@Composable
fun MarginalReaderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MrTypography,
        content = content,
    )
}
