package io.github.ddauriz97.documenti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.settings.AppSettings
import io.github.ddauriz97.documenti.settings.ThemeMode
import io.github.ddauriz97.documenti.util.findActivity

/** Plus Jakarta Sans, inclusa nell'app (licenza SIL Open Font License). */
val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)

private fun TextStyle.jakarta(weight: FontWeight? = null) =
    copy(fontFamily = Jakarta, fontWeight = weight ?: fontWeight)

private val Base = Typography()

private val AppTypography = Typography(
    displayLarge = Base.displayLarge.jakarta(FontWeight.Bold),
    displayMedium = Base.displayMedium.jakarta(FontWeight.Bold),
    displaySmall = Base.displaySmall.jakarta(FontWeight.Bold),
    headlineLarge = Base.headlineLarge.jakarta(FontWeight.Bold),
    headlineMedium = Base.headlineMedium.jakarta(FontWeight.Bold),
    headlineSmall = Base.headlineSmall.jakarta(FontWeight.Bold),
    titleLarge = Base.titleLarge.jakarta(FontWeight.SemiBold),
    titleMedium = Base.titleMedium.jakarta(FontWeight.SemiBold),
    titleSmall = Base.titleSmall.jakarta(FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.jakarta(),
    bodyMedium = Base.bodyMedium.jakarta(),
    bodySmall = Base.bodySmall.jakarta(),
    labelLarge = Base.labelLarge.jakarta(FontWeight.SemiBold),
    labelMedium = Base.labelMedium.jakarta(FontWeight.Medium),
    labelSmall = Base.labelSmall.jakarta(FontWeight.Medium),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6A63),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA3F2E8),
    onPrimaryContainer = Color(0xFF00201D),
    secondary = Color(0xFF4A6360),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCE8E4),
    onSecondaryContainer = Color(0xFF051F1D),
    tertiary = Color(0xFF8B5000),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5FAF8),
    onBackground = Color(0xFF171D1C),
    surface = Color(0xFFF5FAF8),
    onSurface = Color(0xFF171D1C),
    surfaceVariant = Color(0xFFDAE5E2),
    onSurfaceVariant = Color(0xFF3F4947),
    outline = Color(0xFF6F7977),
    outlineVariant = Color(0xFFBEC9C6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEDF4F2),
    surfaceContainer = Color(0xFFE7EEEC),
    surfaceContainerHigh = Color(0xFFE1E8E6),
    surfaceContainerHighest = Color(0xFFDCE3E1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF87D6CC),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF00504A),
    onPrimaryContainer = Color(0xFFA3F2E8),
    secondary = Color(0xFFB1CCC8),
    onSecondary = Color(0xFF1C3532),
    secondaryContainer = Color(0xFF324B48),
    onSecondaryContainer = Color(0xFFCCE8E4),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFDEE4E2),
    surface = Color(0xFF0E1514),
    onSurface = Color(0xFFDEE4E2),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBEC9C6),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4947),
    surfaceContainerLowest = Color(0xFF090F0F),
    surfaceContainerLow = Color(0xFF161D1C),
    surfaceContainer = Color(0xFF1B2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635),
)

@Composable
fun DocumentiTheme(content: @Composable () -> Unit) {
    val mode by AppSettings.theme.collectAsStateWithLifecycle()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
