package com.example.pagekeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PageKeeperTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PageKeeperTheme.colors.bgMain),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = getString(R.string.app_name),
                        style = PageKeeperTheme.typography.titleLBold,
                        color = PageKeeperTheme.colors.textPrimary,
                    )
                }
            }
        }
    }
}
