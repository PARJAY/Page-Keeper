package com.example.pagekeeper.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme

private val LoaderTrackColor = Color(0xFFE8E4D8)
private val ScrimColor = Color.Black.copy(alpha = 0.4f)

const val IMPORT_LOADING_OVERLAY_TAG = "import_loading_overlay"

@Composable
fun ImportLoadingOverlay(
    modifier: Modifier = Modifier,
) {
    val loadingDescription = stringResource(id = R.string.cd_importing_book)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScrimColor)
            .testTag(IMPORT_LOADING_OVERLAY_TAG)
            .semantics {
                contentDescription = loadingDescription
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { change -> change.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = PageKeeperTheme.colors.primary,
            trackColor = LoaderTrackColor,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 412, heightDp = 640)
@Composable
private fun ImportLoadingOverlayPreview() {
    PageKeeperTheme {
        ImportLoadingOverlay()
    }
}
