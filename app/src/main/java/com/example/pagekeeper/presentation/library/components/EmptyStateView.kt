package com.example.pagekeeper.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme

@Composable
fun CategoryEmptyState(
    filter: BookFilter,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeColor: Color = PageKeeperTheme.colors.bgActive,
) {
    val colors = PageKeeperTheme.colors
    val typography = PageKeeperTheme.typography

    val iconRes: Int
    val iconAlpha: Float
    val titleRes: Int
    val subtitleRes: Int
    when (filter) {
        BookFilter.ALL -> {
            iconRes = R.drawable.ic_book_logo
            iconAlpha = 0.5f
            titleRes = R.string.empty_library_title
            subtitleRes = R.string.empty_library_subtitle
        }
        BookFilter.FAVORITES -> {
            iconRes = R.drawable.ic_favorites_empty
            iconAlpha = 1f
            titleRes = R.string.empty_favorites_title
            subtitleRes = R.string.empty_favorites_subtitle
        }
        BookFilter.FINISHED -> {
            iconRes = R.drawable.ic_finished_empty
            iconAlpha = 1f
            titleRes = R.string.empty_finished_title
            subtitleRes = R.string.empty_finished_subtitle
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(72.dp)
                        .alpha(iconAlpha),
                    tint = colors.icons,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(id = titleRes),
                    style = typography.titleLBold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(id = subtitleRes),
                    style = typography.bodyMRegular,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            if (filter == BookFilter.ALL) {
                ImportBookButton(onClick = onImportClick)
            }
        }
    }
}

@Composable
fun SearchNoResultsView(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            text = stringResource(id = R.string.search_no_results),
            style = PageKeeperTheme.typography.titleMMedium,
            color = PageKeeperTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CategoryEmptyStatePreviewBase(filter: BookFilter) {
    PageKeeperTheme {
        CategoryEmptyState(filter = filter, onImportClick = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 640)
@Composable
private fun LibraryEmptyStatePreview() {
    CategoryEmptyStatePreviewBase(filter = BookFilter.ALL)
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 640)
@Composable
private fun FavoritesEmptyStatePreview() {
    CategoryEmptyStatePreviewBase(filter = BookFilter.FAVORITES)
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 640)
@Composable
private fun FinishedEmptyStatePreview() {
    CategoryEmptyStatePreviewBase(filter = BookFilter.FINISHED)
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 240)
@Composable
private fun SearchNoResultsPreview() {
    PageKeeperTheme {
        SearchNoResultsView()
    }
}
