package com.example.pagekeeper.testing

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme

fun ComposeContentTestRule.setThemedContent(
    content: @Composable () -> Unit,
) {
    setContent {
        PageKeeperTheme(content = content)
    }
}
