package com.rebelroot.docscannerpro.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import com.rebelroot.docscannerpro.R

private val DarkColorScheme = darkColorScheme(
    primaryContainer = NeutralPrimaryContainerDark,
    onPrimaryContainer = NeutralOnPrimaryContainerDark,
    secondaryContainer = NeutralSecondaryContainerDark,
    onSecondaryContainer = NeutralOnSecondaryContainerDark,
    onBackground = NeutralTextDark,
    onSurface = NeutralTextDark,
    surfaceVariant = NeutralSurfaceVariantDark,
    onSurfaceVariant = NeutralTextSecondaryDark,
    outline = NeutralOutlineDark
)
private val LightColorScheme = lightColorScheme(
    primaryContainer = NeutralPrimaryContainer,
    onPrimaryContainer = NeutralOnPrimaryContainer,
    secondaryContainer = NeutralSecondaryContainer,
    onSecondaryContainer = NeutralOnSecondaryContainer,
    onBackground = NeutralTextLight,
    onSurface = NeutralTextLight,
    surfaceVariant = NeutralSurfaceVariantLight,
    onSurfaceVariant = NeutralTextSecondaryLight,
    outline = NeutralOutlineLight
)
@Composable
fun ScanovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val brandPrimary = colorResource(R.color.scanova_primary)
    val brandSecondary = colorResource(R.color.scanova_secondary)
    val background = colorResource(
        if (darkTheme) R.color.scanova_dark_background else R.color.scanova_light_background
    )
    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = brandSecondary,
            onPrimary = background,
            secondary = brandSecondary,
            onSecondary = background,
            background = background,
            surface = background
        )
    } else {
        LightColorScheme.copy(
            primary = brandPrimary,
            onPrimary = Color.Black,
            secondary = brandSecondary,
            onSecondary = NeutralTextLight,
            background = background,
            surface = background
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
