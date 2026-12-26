package com.example.pagekeeper.presentation.library.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.components.PageKeeperIconButton
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.TopBarMode

const val SEARCH_INPUT_TAG = "library_search_input"

@Composable
fun LibraryTopBar(
    @StringRes titleRes: Int,
    topBarMode: TopBarMode,
    onMenuClick: () -> Unit,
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
    val colors = PageKeeperTheme.colors

    when (topBarMode) {
        TopBarMode.Normal -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .background(colors.bgMain)
                    .statusBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageKeeperIconButton(
                    iconRes = R.drawable.ic_menu,
                    contentDescriptionRes = R.string.cd_open_menu,
                    onClick = onMenuClick,
                )
                Text(
                    text = stringResource(id = titleRes),
                    style = PageKeeperTheme.typography.titleMMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PageKeeperIconButton(
                    iconRes = R.drawable.ic_search,
                    contentDescriptionRes = R.string.cd_search_books,
                    onClick = onEnterSearch,
                )
            }
        }

        is TopBarMode.Search -> {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(colors.bgMain)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PageKeeperIconButton(
                        iconRes = R.drawable.ic_back,
                        contentDescriptionRes = R.string.cd_exit_search,
                        onClick = onExitSearch,
                    )

                    BasicTextField(
                        value = topBarMode.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = PageKeeperTheme.typography.bodyLRegular.copy(
                            color = colors.textPrimary,
                        ),
                        cursorBrush = SolidColor(colors.icons),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(SEARCH_INPUT_TAG)
                            .focusRequester(focusRequester),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (topBarMode.query.isEmpty()) {
                                    Text(
                                        text = stringResource(id = R.string.search_placeholder),
                                        style = PageKeeperTheme.typography.bodyLRegular,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )

                    if (topBarMode.query.isNotEmpty()) {
                        PageKeeperIconButton(
                            iconRes = R.drawable.ic_cancel,
                            contentDescriptionRes = R.string.cd_clear_search,
                            onClick = onClearSearch,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.divider,
                )
            }
        }

        is TopBarMode.Selection -> {
            SelectionTopBarRow(
                selectedCount = topBarMode.selectedIds.size,
                onExitSelection = onExitSelection,
                onAddSelectedToFavorites = onAddSelectedToFavorites,
                onShareSelected = onShareSelected,
                onDeleteSelected = onDeleteSelected,
                modifier = modifier
                    .background(colors.bgMain)
                    .statusBarsPadding(),
            )
        }
    }
}

@Composable
internal fun SelectionTopBarRow(
    selectedCount: Int,
    onExitSelection: () -> Unit,
    onAddSelectedToFavorites: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PageKeeperTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageKeeperIconButton(
            iconRes = R.drawable.ic_back,
            contentDescriptionRes = R.string.cd_exit_selection,
            onClick = onExitSelection,
        )
        Text(
            text = stringResource(id = R.string.selection_count, selectedCount),
            style = PageKeeperTheme.typography.titleMMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
        )
        PageKeeperIconButton(
            iconRes = R.drawable.ic_favorite_outline,
            contentDescriptionRes = R.string.cd_add_selected_to_favorites,
            onClick = onAddSelectedToFavorites,
        )
        PageKeeperIconButton(
            iconRes = R.drawable.ic_share,
            contentDescriptionRes = R.string.cd_share_selected,
            onClick = onShareSelected,
        )
        PageKeeperIconButton(
            iconRes = R.drawable.ic_delete,
            contentDescriptionRes = R.string.cd_delete_selected,
            onClick = onDeleteSelected,
        )
    }
}

@Composable
private fun LibraryTopBarPreviewBase(
    topBarMode: TopBarMode,
    @StringRes titleRes: Int = R.string.nav_library,
) {
    PageKeeperTheme {
        LibraryTopBar(
            titleRes = titleRes,
            topBarMode = topBarMode,
            onMenuClick = {},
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

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun LibraryTopBarNormalPreview() {
    LibraryTopBarPreviewBase(topBarMode = TopBarMode.Normal)
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun LibraryTopBarSearchEmptyPreview() {
    LibraryTopBarPreviewBase(topBarMode = TopBarMode.Search(query = ""))
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun LibraryTopBarSearchTypedPreview() {
    LibraryTopBarPreviewBase(topBarMode = TopBarMode.Search(query = "Harry Potter"))
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun LibraryTopBarSelectionPreview() {
    LibraryTopBarPreviewBase(topBarMode = TopBarMode.Selection(selectedIds = setOf("1", "2")))
}
