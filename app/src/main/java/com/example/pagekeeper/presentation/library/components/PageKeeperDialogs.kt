package com.example.pagekeeper.presentation.library.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.LibraryDialog

@Composable
fun LibraryDialogHost(
    dialog: LibraryDialog?,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (dialog == null) return

    val colors = PageKeeperTheme.colors
    val typography = PageKeeperTheme.typography

    val (title, text) = when (dialog) {
        LibraryDialog.UnsupportedFormat ->
            stringResource(id = R.string.dialog_unsupported_title) to
                R.string.dialog_unsupported_message

        is LibraryDialog.DeleteSingle ->
            stringResource(id = R.string.dialog_delete_single_title, dialog.bookTitle) to
                R.string.dialog_delete_single_message

        is LibraryDialog.DeleteMultiple ->
            stringResource(id = R.string.dialog_delete_multi_title, dialog.bookIds.size) to
                R.string.dialog_delete_multi_message
    }

    val isUnsupportedFormat = dialog is LibraryDialog.UnsupportedFormat
    val confirmLabel = if (isUnsupportedFormat) R.string.dialog_action_ok else R.string.dialog_action_delete
    val dismissLabel = if (isUnsupportedFormat) null else R.string.dialog_action_cancel
    val confirmColor = if (isUnsupportedFormat) colors.textPrimary else colors.stateAlert
    val onConfirm = if (isUnsupportedFormat) onDismiss else onConfirmDelete

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.bgMain,
        title = {
            Text(
                text = title,
                style = typography.titleMMedium,
                color = colors.textPrimary,
            )
        },
        text = {
            Text(
                text = stringResource(text),
                style = typography.bodyMRegular,
                color = colors.textSecondary,
            )
        },
        dismissButton = dismissLabel?.let { label ->
            {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(label),
                        style = typography.bodyMMedium,
                        color = colors.textPrimary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(confirmLabel),
                    style = typography.bodyMMedium,
                    color = confirmColor,
                )
            }
        },
    )
}

@Composable
private fun LibraryDialogHostPreviewBase(dialog: LibraryDialog) {
    PageKeeperTheme {
        LibraryDialogHost(
            dialog = dialog,
            onConfirmDelete = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun UnsupportedFormatDialogPreview() {
    LibraryDialogHostPreviewBase(dialog = LibraryDialog.UnsupportedFormat)
}

@Preview(showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun DeleteSingleDialogPreview() {
    LibraryDialogHostPreviewBase(
        dialog = LibraryDialog.DeleteSingle(
            bookId = "1",
            bookTitle = "The Adventures of Tom Sawyer",
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun DeleteMultipleDialogPreview() {
    LibraryDialogHostPreviewBase(
        dialog = LibraryDialog.DeleteMultiple(bookIds = setOf("1", "2")),
    )
}
