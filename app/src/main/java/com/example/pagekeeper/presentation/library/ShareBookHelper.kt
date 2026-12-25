package com.example.pagekeeper.presentation.library

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.example.pagekeeper.R

private const val FB2_MIME_TYPE = "application/octet-stream"

fun launchBookShareSheet(
    context: Context,
    shareUris: List<String>,
) {
    if (shareUris.isEmpty()) return

    val parsedUris = shareUris.map { it.toUri() }
    val shareIntent =
        if (parsedUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = FB2_MIME_TYPE
                putExtra(Intent.EXTRA_STREAM, parsedUris.single())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = FB2_MIME_TYPE
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(parsedUris))
            }
        }.apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri(null, parsedUris.first()).apply {
                parsedUris.drop(1).forEach { uri ->
                    addItem(ClipData.Item(uri))
                }
            }
        }

    val chooserTitle = context.getString(
        if (parsedUris.size == 1) R.string.share_chooser_single else R.string.share_chooser_multiple,
    )
    val chooser = Intent.createChooser(shareIntent, chooserTitle)
    runCatching { context.startActivity(chooser) }
}
