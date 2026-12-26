package com.example.pagekeeper.presentation.library.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.components.PageKeeperIconButton
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.TopBarMode

const val WIDE_SEARCH_PILL_TAG = "wide_search_pill"

@Composable
fun WideLibraryHeader(
    topBarMode: TopBarMode,
    onEnterSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onExitSearch: () -> Unit,
    onExitSelection: () -> Unit,
    onAddSelectedToFavorites: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (topBarMode) {
        TopBarMode.Normal, is TopBarMode.Search -> {
            WideSearchHeader(
                searchMode = topBarMode as? TopBarMode.Search,
                onEnterSearch = onEnterSearch,
                onQueryChange = onQueryChange,
                onClearSearch = onClearSearch,
                onExitSearch = onExitSearch,
                modifier = modifier,
            )
        }

        is TopBarMode.Selection -> {
            SelectionTopBarRow(
                selectedCount = topBarMode.selectedIds.size,
                onExitSelection = onExitSelection,
                onAddSelectedToFavorites = onAddSelectedToFavorites,
                onShareSelected = onShareSelected,
                onDeleteSelected = onDeleteSelected,
                modifier = modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun WideSearchHeader(
    searchMode: TopBarMode.Search?,
    onEnterSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onExitSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PageKeeperTheme.colors
    val isSearchActive = searchMode != null
    val query = searchMode?.query.orEmpty()
    val pillShape = RoundedCornerShape(28.dp)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        } else {
            focusManager.clearFocus()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .testTag(WIDE_SEARCH_PILL_TAG)
                    .height(40.dp)
                    .clip(pillShape)
                    .background(colors.bgMain)
                    .then(
                        if (!isSearchActive) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClick = onEnterSearch,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .animateContentSize()
                    .then(
                        if (isSearchActive) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .widthIn(max = 292.dp)
                                .fillMaxWidth()
                        },
                    )
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = PageKeeperTheme.typography.bodyMRegular.copy(
                        color = colors.textPrimary,
                    ),
                    cursorBrush = SolidColor(colors.icons),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(SEARCH_INPUT_TAG)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !isSearchActive) {
                                onEnterSearch()
                            }
                        },
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.search_placeholder),
                                    style = PageKeeperTheme.typography.bodyMRegular,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                    },
                )

                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 40.dp) {
                    val iconRes: Int
                    val contentDescriptionRes: Int
                    val onTrailingClick: () -> Unit
                    when {
                        !isSearchActive -> {
                            iconRes = R.drawable.ic_search
                            contentDescriptionRes = R.string.cd_search_books
                            onTrailingClick = onEnterSearch
                        }
                        query.isNotEmpty() -> {
                            iconRes = R.drawable.ic_cancel
                            contentDescriptionRes = R.string.cd_clear_search
                            onTrailingClick = onClearSearch
                        }
                        else -> {
                            iconRes = R.drawable.ic_cancel
                            contentDescriptionRes = R.string.cd_exit_search
                            onTrailingClick = onExitSearch
                        }
                    }

                    PageKeeperIconButton(
                        iconRes = iconRes,
                        contentDescriptionRes = contentDescriptionRes,
                        onClick = onTrailingClick,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        if (isSearchActive) {
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.divider,
            )
        }
    }
}

@Composable
private fun WideLibraryHeaderPreviewBase(topBarMode: TopBarMode) {
    PageKeeperTheme {
        Box(modifier = Modifier.background(PageKeeperTheme.colors.tabletBlockBg)) {
            WideLibraryHeader(
                topBarMode = topBarMode,
                onEnterSearch = {},
                onQueryChange = {},
                onClearSearch = {},
                onExitSearch = {},
                onExitSelection = {},
                onAddSelectedToFavorites = {},
                onShareSelected = {},
                onDeleteSelected = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 720)
@Composable
private fun WideLibraryHeaderIdlePreview() {
    WideLibraryHeaderPreviewBase(topBarMode = TopBarMode.Normal)
}

@Preview(showBackground = true, widthDp = 720)
@Composable
private fun WideLibraryHeaderSearchActivePreview() {
    WideLibraryHeaderPreviewBase(topBarMode = TopBarMode.Search(query = "Harry Potter"))
}

@Preview(showBackground = true, widthDp = 720)
@Composable
private fun WideLibraryHeaderSelectionPreview() {
    WideLibraryHeaderPreviewBase(topBarMode = TopBarMode.Selection(selectedIds = setOf("b1")))
}
