package com.example.pagekeeper.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidBookFileStorageTest {

    private lateinit var context: Context
    private lateinit var storage: AndroidBookFileStorage
    private lateinit var sourceFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        storage = AndroidBookFileStorage(context, Dispatchers.IO)
        sourceFile = File(context.cacheDir, "sample_book.fb2").apply {
            writeText("<FictionBook><description/></FictionBook>")
        }
    }

    @After
    fun tearDown() {
        sourceFile.delete()
        File(context.filesDir, "books").deleteRecursively()
        File(context.filesDir, "covers").deleteRecursively()
        File(context.filesDir, "tmp").deleteRecursively()
    }

    // T3.10: Copy + SHA-256 hash, promote to books/, cover validation, FileProvider URI, cleanup
    @Test
    fun fullLifecycle_copyHashPromoteCoverShareAndDelete() = runTest {
        val sourceUri = Uri.fromFile(sourceFile).toString()

        assertThat(storage.getDisplayName(sourceUri)).isEqualTo("sample_book.fb2")

        val copy1 = storage.copyToTempAndHash(sourceUri)
        val copy2 = storage.copyToTempAndHash(sourceUri)
        assertThat(copy1.contentHash).isEqualTo(copy2.contentHash)
        assertThat(copy1.contentHash).hasLength(64)
        storage.deleteTemp(copy2.tempFile)

        val relativeBookPath = storage.promoteTempBook(copy1.tempFile, "test-id")
        assertThat(relativeBookPath).isEqualTo("books/test-id.fb2")
        assertThat(File(context.filesDir, relativeBookPath).exists()).isTrue()

        // Invalid bytes rejected for cover
        assertThat(storage.saveCover("test-id", "not-an-image".toByteArray())).isNull()

        // Valid PNG bytes saved cleanly
        val pngBytes = ByteArrayOutputStream().use { out ->
            Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        val relativeCoverPath = storage.saveCover("test-id", pngBytes)
        assertThat(relativeCoverPath).isEqualTo("covers/test-id.img")
        assertThat(File(context.filesDir, relativeCoverPath!!).exists()).isTrue()

        // FileProvider content:// URI minted cleanly
        val shareUri = storage.getShareUri(relativeBookPath)
        assertThat(shareUri).isNotNull()
        assertThat(shareUri).startsWith("content://${context.packageName}.fileprovider/books/test-id.fb2")

        // Delete removes both internal files
        storage.deleteBookFiles(relativeBookPath, relativeCoverPath)
        assertThat(File(context.filesDir, relativeBookPath).exists()).isFalse()
        assertThat(File(context.filesDir, relativeCoverPath).exists()).isFalse()
    }
}
