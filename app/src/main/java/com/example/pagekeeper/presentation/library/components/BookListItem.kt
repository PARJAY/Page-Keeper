package com.example.pagekeeper.presentation.library.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.pagekeeper.R
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import java.io.File

@Composable
fun BookListItem(
    book: Book,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFinished: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    isOnElevatedSurface: Boolean = false,
) {
    val colors = PageKeeperTheme.colors
    val cardShape = RoundedCornerShape(8.dp)

    val containerColor = when {
        isSelectionMode && isSelected -> colors.bgCard
        isSelectionMode -> colors.bgMain
        else -> Color.Transparent
    }
    val showSelectionBorder = isSelectionMode && !isSelected && !isOnElevatedSurface
    val placeholderBg = when {
        isSelectionMode && !isSelected -> colors.bgActive
        isOnElevatedSurface -> colors.bgMain
        else -> colors.bgActive
    }

    val cardModifier = modifier
        .fillMaxWidth()
        .clip(cardShape)
        .background(containerColor)
        .then(
            if (showSelectionBorder) {
                Modifier.border(width = 1.dp, color = colors.divider, shape = cardShape)
            } else {
                Modifier
            },
        )
        .semantics {
            if (isSelectionMode) {
                selected = isSelected
            }
        }
        .combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        )
        .padding(12.dp)

    Row(
        modifier = cardModifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            Icon(
                painter = painterResource(
                    id = if (isSelected) {
                        R.drawable.ic_checkbox_checked
                    } else {
                        R.drawable.ic_checkbox_unchecked
                    },
                ),
                contentDescription = stringResource(
                    id = if (isSelected) R.string.cd_book_selected else R.string.cd_book_not_selected,
                ),
                modifier = Modifier.size(24.dp),
                tint = if (isSelected) Color.Unspecified else colors.icons,
            )
        }

        BookCover(
            coverPath = book.coverPath,
            contentDescription = book.title,
            width = 104.dp,
            height = 156.dp,
            placeholderIconSize = 48.dp,
            placeholderBackground = placeholderBg,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .height(156.dp)
                .padding(vertical = 8.dp),
        ) {
            BookTitleAndAuthor(
                title = book.title,
                author = book.author,
                titleMaxLines = 2,
            )

            Spacer(modifier = Modifier.weight(1f))

            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 32.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookToggleActionIcon(
                        isActive = book.isFavorite,
                        inactiveIconRes = R.drawable.ic_favorite_outline,
                        activeIconRes = R.drawable.ic_favorite_filled,
                        inactiveDescriptionRes = R.string.cd_favorite_add,
                        activeDescriptionRes = R.string.cd_favorite_remove,
                        activeTint = colors.primary,
                        enabled = !isSelectionMode,
                        onClick = onToggleFavorite,
                    )
                    BookToggleActionIcon(
                        isActive = book.isFinished,
                        inactiveIconRes = R.drawable.ic_finish_outline,
                        activeIconRes = R.drawable.ic_finish_filled,
                        inactiveDescriptionRes = R.string.cd_finished_mark,
                        activeDescriptionRes = R.string.cd_finished_unmark,
                        activeTint = colors.stateFinished,
                        enabled = !isSelectionMode,
                        onClick = onToggleFinished,
                    )
                    BookActionIcon(
                        iconRes = R.drawable.ic_share,
                        contentDescriptionRes = R.string.cd_share_book,
                        enabled = !isSelectionMode,
                        onClick = onShare,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    BookActionIcon(
                        iconRes = R.drawable.ic_delete,
                        contentDescriptionRes = R.string.cd_delete_book,
                        enabled = !isSelectionMode,
                        onClick = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
fun BookSearchResultItem(
    book: Book,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOnElevatedSurface: Boolean = false,
) {
    val colors = PageKeeperTheme.colors
    val placeholderBg = if (isOnElevatedSurface) colors.bgMain else colors.bgActive

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(
            coverPath = book.coverPath,
            contentDescription = book.title,
            width = 40.dp,
            height = 60.dp,
            placeholderIconSize = 20.dp,
            placeholderBackground = placeholderBg,
        )

        Column(modifier = Modifier.weight(1f)) {
            BookTitleAndAuthor(
                title = book.title,
                author = book.author,
                titleMaxLines = 1,
            )
        }
    }
}

@Composable
private fun BookTitleAndAuthor(
    title: String,
    author: String,
    titleMaxLines: Int,
) {
    val colors = PageKeeperTheme.colors
    Text(
        text = title,
        style = PageKeeperTheme.typography.titleSMedium,
        color = colors.textPrimary,
        maxLines = titleMaxLines,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = author,
        style = PageKeeperTheme.typography.bodySRegular,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun BookToggleActionIcon(
    isActive: Boolean,
    @DrawableRes inactiveIconRes: Int,
    @DrawableRes activeIconRes: Int,
    @StringRes inactiveDescriptionRes: Int,
    @StringRes activeDescriptionRes: Int,
    activeTint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    BookActionIcon(
        iconRes = if (isActive) activeIconRes else inactiveIconRes,
        contentDescriptionRes = if (isActive) activeDescriptionRes else inactiveDescriptionRes,
        tint = if (isActive) activeTint else PageKeeperTheme.colors.icons,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun BookActionIcon(
    @DrawableRes iconRes: Int,
    @StringRes contentDescriptionRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    tint: Color = PageKeeperTheme.colors.icons,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(32.dp),
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = stringResource(id = contentDescriptionRes),
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
    }
}

@Composable
private fun BookCover(
    coverPath: String?,
    contentDescription: String,
    width: Dp,
    height: Dp,
    placeholderIconSize: Dp,
    placeholderBackground: Color,
) {
    val coverShape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(coverShape)
            .background(placeholderBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_book_logo),
            contentDescription = if (coverPath == null) {
                stringResource(id = R.string.cd_book_cover_placeholder)
            } else {
                null
            },
            modifier = Modifier
                .size(placeholderIconSize)
                .alpha(0.6f),
            tint = PageKeeperTheme.colors.icons,
        )

        if (coverPath != null) {
            AsyncImage(
                model = File(coverPath),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412)
@Composable
private fun BookListItemDefaultPreview() {
    PageKeeperTheme {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookListItemPreview(
                book = previewBook(isFavorite = false, isFinished = false),
            )
            BookListItemPreview(
                book = previewBook(
                    title = "The Fellowship of the Ring (Book 1) (Illustrated Edition)",
                    author = "J.R.R. Tolkien",
                    isFavorite = true,
                    isFinished = true,
                ),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412)
@Composable
private fun BookListItemSelectionPreview() {
    PageKeeperTheme {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookListItemPreview(
                book = previewBook(),
                isSelectionMode = true,
                isSelected = true,
            )
            BookListItemPreview(
                book = previewBook(title = "The Light Fantastic", author = "Terry Pratchett"),
                isSelectionMode = true,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412)
@Composable
private fun BookSearchResultItemPreview() {
    PageKeeperTheme {
        BookSearchResultItem(
            book = previewBook(
                title = "Harry Potter and the Philosopher's Stone",
                author = "J.K. Rowling",
            ),
            onClick = {},
            onLongClick = {},
        )
    }
}

private fun previewBook(
    title: String = "The Adventures of Tom Sawyer",
    author: String = "Mark Twain",
    isFavorite: Boolean = false,
    isFinished: Boolean = false,
): Book = Book(
    id = "preview-1",
    title = title,
    author = author,
    filePath = "books/preview-1.fb2",
    coverPath = null,
    dateAdded = 1_000L,
    isFavorite = isFavorite,
    isFinished = isFinished,
)

@Composable
private fun BookListItemPreview(
    book: Book,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
) {
    BookListItem(
        book = book,
        isSelectionMode = isSelectionMode,
        isSelected = isSelected,
        onClick = {},
        onLongClick = {},
        onToggleFavorite = {},
        onToggleFinished = {},
        onShare = {},
        onDelete = {},
    )
}
