package com.example.pagekeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.BookCollectionViewModel
import com.example.pagekeeper.presentation.navigation.PageKeeperApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val libraryViewModel: BookCollectionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition {
            !libraryViewModel.uiState.value.isInitialLoadComplete
        }
        enableEdgeToEdge()
        setContent {
            PageKeeperTheme {
                PageKeeperApp(viewModel = libraryViewModel)
            }
        }
    }
}
