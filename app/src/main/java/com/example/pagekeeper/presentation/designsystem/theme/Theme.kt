package com.example.pagekeeper.presentation.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun PageKeeperTheme(
    content: @Composable () -> Unit,
) {
    val colors = PageKeeperColors()
    val typography = PageKeeperTypography()

    CompositionLocalProvider(
        LocalPageKeeperColors provides colors,
        LocalPageKeeperTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = PageKeeperLightColorScheme,
            typography = typography.toMaterialTypography(),
            content = content,
        )
    }
}

object PageKeeperTheme {
    val colors: PageKeeperColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPageKeeperColors.current

    val typography: PageKeeperTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPageKeeperTypography.current
}
