package com.example.pagekeeper.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.designsystem.util.ObserveAsEvents
import com.example.pagekeeper.presentation.library.BookCollectionViewModel
import com.example.pagekeeper.presentation.library.LibraryAction
import com.example.pagekeeper.presentation.library.LibraryContent
import com.example.pagekeeper.presentation.library.LibraryEffect
import com.example.pagekeeper.presentation.library.LibraryUiState
import com.example.pagekeeper.presentation.library.TopBarMode
import com.example.pagekeeper.presentation.library.components.ImportLoadingOverlay
import com.example.pagekeeper.presentation.library.components.LibraryDialogHost
import com.example.pagekeeper.presentation.library.components.LibraryTopBar
import com.example.pagekeeper.presentation.library.launchBookShareSheet
import com.example.pagekeeper.presentation.library.previewBookList
import com.example.pagekeeper.presentation.library.toStringRes
import kotlinx.coroutines.launch

@Composable
fun PageKeeperApp(
    viewModel: BookCollectionViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val backStack = rememberNavBackStack(PageKeeperRoute.Library)

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onAction(LibraryAction.ImportFileSelected(uri.toString()))
        }
    }

    ObserveAsEvents(flow = viewModel.effects) { effect ->
        when (effect) {
            is LibraryEffect.LaunchShareSheet -> {
                launchBookShareSheet(context, effect.shareUris)
            }
            is LibraryEffect.ShowMessage -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = resources.getString(effect.message.toStringRes()),
                    )
                }
            }
        }
    }

    PageKeeperNavShell(
        uiState = uiState,
        backStack = backStack,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onImportClick = { filePickerLauncher.launch(arrayOf("*/*")) },
        modifier = modifier,
    )
}

@Composable
internal fun PageKeeperNavShell(
    uiState: LibraryUiState,
    backStack: NavBackStack<NavKey>,
    snackbarHostState: SnackbarHostState,
    onAction: (LibraryAction) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentRoute = backStack.lastOrNull() as? PageKeeperRoute ?: PageKeeperRoute.Library
    val currentDestination = currentRoute.toTopLevelDestination()

    LaunchedEffect(currentDestination) {
        if (uiState.activeFilter != currentDestination.filter) {
            onAction(LibraryAction.SelectFilter(currentDestination.filter))
        }
    }

    val libraryBody: @Composable () -> Unit = {
        LibraryContent(
            uiState = uiState,
            onAction = onAction,
            onImportClick = onImportClick,
        )
    }

    PageKeeperMobileShell(
        uiState = uiState,
        currentDestination = currentDestination,
        onSelectDestination = { destination ->
            navigateToTopLevel(backStack, destination)
        },
        snackbarHostState = snackbarHostState,
        onAction = onAction,
        onImportClick = onImportClick,
        modifier = modifier,
    ) { contentModifier ->
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLastOrNull()
                }
            },
            modifier = contentModifier,
            entryProvider = entryProvider {
                entry<PageKeeperRoute.Library> { libraryBody() }
                entry<PageKeeperRoute.Favorites> { libraryBody() }
                entry<PageKeeperRoute.Finished> { libraryBody() }
            },
        )
    }
}

@Composable
internal fun PageKeeperMobileShell(
    uiState: LibraryUiState,
    currentDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    snackbarHostState: SnackbarHostState,
    onAction: (LibraryAction) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !uiState.isImporting && uiState.topBarMode is TopBarMode.Normal,
            scrimColor = Color.Black.copy(alpha = 0.4f),
            drawerContent = {
                PageKeeperDrawerSheet(
                    currentDestination = currentDestination,
                    onSelectDestination = { destination ->
                        coroutineScope.launch { drawerState.close() }
                        onSelectDestination(destination)
                    },
                    onImportClick = {
                        coroutineScope.launch { drawerState.close() }
                        onImportClick()
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    },
                )
            },
        ) {
            Scaffold(
                containerColor = PageKeeperTheme.colors.bgMain,
                topBar = {
                    LibraryTopBar(
                        titleRes = currentDestination.labelRes,
                        topBarMode = uiState.topBarMode,
                        onMenuClick = {
                            coroutineScope.launch { drawerState.open() }
                        },
                        onEnterSearch = { onAction(LibraryAction.EnterSearch) },
                        onQueryChange = { query -> onAction(LibraryAction.UpdateSearchQuery(query)) },
                        onClearSearch = { onAction(LibraryAction.ClearSearchQuery) },
                        onExitSearch = { onAction(LibraryAction.ExitSearch) },
                        onExitSelection = { onAction(LibraryAction.ExitSelection) },
                        onAddSelectedToFavorites = { onAction(LibraryAction.AddSelectedToFavorites) },
                        onShareSelected = { onAction(LibraryAction.RequestShareSelected) },
                        onDeleteSelected = { onAction(LibraryAction.RequestDeleteSelected) },
                    )
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { innerPadding ->
                content(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }

        BackHandler(
            enabled = drawerState.isOpen || uiState.topBarMode !is TopBarMode.Normal,
        ) {
            when {
                drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
                uiState.topBarMode is TopBarMode.Search -> onAction(LibraryAction.ExitSearch)
                uiState.topBarMode is TopBarMode.Selection -> onAction(LibraryAction.ExitSelection)
                else -> Unit
            }
        }

        LibraryDialogHost(
            dialog = uiState.activeDialog,
            onConfirmDelete = { onAction(LibraryAction.ConfirmDelete) },
            onDismiss = { onAction(LibraryAction.DismissDialog) },
        )

        if (uiState.isImporting) {
            ImportLoadingOverlay()
        }
    }
}

internal fun navigateToTopLevel(
    backStack: MutableList<NavKey>,
    destination: TopLevelDestination,
) {
    val targetRoute = destination.route
    if (backStack.lastOrNull() == targetRoute) return
    backStack.clear()
    backStack.add(PageKeeperRoute.Library)
    if (targetRoute != PageKeeperRoute.Library) {
        backStack.add(targetRoute)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun PageKeeperMobileShellPreview() {
    val previewState = LibraryUiState(
        isInitialLoadComplete = true,
        activeFilter = BookFilter.ALL,
        books = previewBookList,
        hasBooksInActiveFilter = true,
    )

    PageKeeperTheme {
        PageKeeperMobileShell(
            uiState = previewState,
            currentDestination = TopLevelDestination.LIBRARY,
            onSelectDestination = {},
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {},
            onImportClick = {},
        ) { contentModifier ->
            LibraryContent(
                uiState = previewState,
                onAction = {},
                onImportClick = {},
                modifier = contentModifier,
            )
        }
    }
}
