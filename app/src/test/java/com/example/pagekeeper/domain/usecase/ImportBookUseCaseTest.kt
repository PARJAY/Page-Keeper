package com.example.pagekeeper.domain.usecase

import com.example.pagekeeper.data.fb2.XmlPullFb2MetadataParser
import com.example.pagekeeper.data.repository.BookRepositoryImpl
import com.example.pagekeeper.domain.model.ImportResult
import com.example.pagekeeper.testing.FakeBookDao
import com.example.pagekeeper.testing.FakeBookFileStorage
import com.google.common.truth.Truth.assertThat
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser

class ImportBookUseCaseTest {

    private lateinit var fakeDao: FakeBookDao
    private lateinit var fakeStorage: FakeBookFileStorage
    private val testDispatcher = StandardTestDispatcher()
    private var nextId = 0
    private var nowMillis = 1_000L

    private lateinit var useCase: ImportBookUseCase

    @Before
    fun setUp() {
        fakeDao = FakeBookDao()
        fakeStorage = FakeBookFileStorage()
        nextId = 0
        nowMillis = 1_000L
        val parser = XmlPullFb2MetadataParser {
            KXmlParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            }
        }
        val repository = BookRepositoryImpl(
            bookDao = fakeDao,
            fileStorage = fakeStorage,
            ioDispatcher = testDispatcher,
        )
        useCase = ImportBookUseCase(
            fileStorage = fakeStorage,
            metadataParser = parser,
            bookRepository = repository,
            ioDispatcher = testDispatcher,
            idGenerator = { "book-${++nextId}" },
            clock = { nowMillis },
        )
    }

    // T3.1: Non-.fb2 extension rejected before copying/parsing; 0 temp files created
    @Test
    fun invoke_nonFb2Extensions_returnsUnsupportedFormatWithoutCreatingTempFiles() = runTest(testDispatcher) {
        val invalidNames = listOf("book.pdf", "notes.txt", "noextension", null)
        invalidNames.forEachIndexed { idx, name ->
            val uri = "content://picker/invalid_$idx"
            fakeStorage.registerSource(uri, name, validFb2Xml().toByteArray())

            val result = useCase(uri)

            assertThat(result).isEqualTo(ImportResult.UnsupportedFormat)
        }
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeStorage.storedFiles).isEmpty()
        assertThat(fakeDao.currentBooks).isEmpty()
    }

    // T3.2: Case-insensitive .FB2 extension accepted
    @Test
    fun invoke_uppercaseFb2Extension_importsSuccessfully() = runTest(testDispatcher) {
        val uri = "content://picker/BOOK.FB2"
        fakeStorage.registerSource(uri, "BOOK.FB2", validFb2Xml(withCover = true).toByteArray())

        val result = useCase(uri)

        assertThat(result).isEqualTo(ImportResult.Success("book-1"))
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeStorage.storedFiles.keys).containsExactly("books/book-1.fb2", "covers/book-1.img")
        assertThat(fakeDao.currentBooks).hasSize(1)
        val saved = fakeDao.currentBooks.single()
        assertThat(saved.title).isEqualTo("Tom Sawyer")
        assertThat(saved.author).isEqualTo("Mark Twain")
        assertThat(saved.filePath).isEqualTo("books/book-1.fb2")
        assertThat(saved.coverPath).isEqualTo("covers/book-1.img")
        assertThat(saved.dateAdded).isEqualTo(1_000L)
    }

    // T3.3: Duplicate content under a different filename rejected via SHA-256 + temp cleaned up
    @Test
    fun invoke_duplicateContentWithDifferentFilename_returnsDuplicateAndCleansTemp() = runTest(testDispatcher) {
        val bytes = validFb2Xml().toByteArray()
        fakeStorage.registerSource("content://picker/original.fb2", "original.fb2", bytes)
        fakeStorage.registerSource("content://picker/copy.fb2", "renamed_copy.fb2", bytes)

        assertThat(useCase("content://picker/original.fb2")).isEqualTo(ImportResult.Success("book-1"))

        val duplicateResult = useCase("content://picker/copy.fb2")

        assertThat(duplicateResult).isEqualTo(ImportResult.DuplicateBook)
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeDao.currentBooks).hasSize(1)
        assertThat(fakeStorage.storedFiles.keys).containsExactly("books/book-1.fb2")
    }

    // T3.4: Malformed XML .fb2 returns ParseError and leaves 0 orphaned files
    @Test
    fun invoke_malformedXmlFb2_returnsParseErrorAndCleansTemp() = runTest(testDispatcher) {
        val uri = "content://picker/corrupt.fb2"
        fakeStorage.registerSource(uri, "corrupt.fb2", "not valid xml".toByteArray())

        val result = useCase(uri)

        assertThat(result).isInstanceOf(ImportResult.ParseError::class.java)
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeStorage.storedFiles).isEmpty()
        assertThat(fakeDao.currentBooks).isEmpty()
    }

    // T3.5: DB insert failure rolls back promoted .fb2 and saved cover image (0 orphaned files)
    @Test
    fun invoke_dbInsertFails_rollsBackPromotedBookAndCoverFiles() = runTest(testDispatcher) {
        val uri = "content://picker/with_cover.fb2"
        fakeStorage.registerSource(uri, "with_cover.fb2", validFb2Xml(withCover = true).toByteArray())
        fakeDao.insertFailure = RuntimeException("Disk full")

        val result = useCase(uri)

        assertThat(result).isInstanceOf(ImportResult.StorageError::class.java)
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeStorage.storedFiles).isEmpty()
        assertThat(fakeDao.currentBooks).isEmpty()
    }

    // T3.6: Missing <book-title> and <author> use filename (without .fb2) and "Unknown Author"
    @Test
    fun invoke_missingTitleAndAuthor_appliesFilenameAndUnknownAuthorFallbacks() = runTest(testDispatcher) {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook>
              <description><title-info></title-info></description>
            </FictionBook>
        """.trimIndent()
        val uri = "content://picker/My_Custom_Book.FB2"
        fakeStorage.registerSource(uri, "My_Custom_Book.FB2", xml.toByteArray())

        val result = useCase(uri)

        assertThat(result).isEqualTo(ImportResult.Success("book-1"))
        val saved = fakeDao.currentBooks.single()
        assertThat(saved.title).isEqualTo("My_Custom_Book")
        assertThat(saved.author).isEqualTo("Unknown Author")
        assertThat(saved.coverPath).isNull()
    }

    @Test
    fun invoke_unreadableCoverBytes_stillImportsBookWithNullCoverPath() = runTest(testDispatcher) {
        val uri = "content://picker/bad_img.fb2"
        fakeStorage.registerSource(uri, "bad_img.fb2", validFb2Xml(withCover = true).toByteArray())
        fakeStorage.rejectCoverBytes = true

        val result = useCase(uri)

        assertThat(result).isEqualTo(ImportResult.Success("book-1"))
        assertThat(fakeDao.currentBooks.single().coverPath).isNull()
        assertThat(fakeStorage.storedFiles.keys).containsExactly("books/book-1.fb2")
    }

    @Test
    fun invoke_storageReadFailure_returnsStorageErrorWithNoTempFiles() = runTest(testDispatcher) {
        val uri = "content://picker/unreadable.fb2"
        fakeStorage.registerSource(uri, "unreadable.fb2", ByteArray(0))
        fakeStorage.copyFailure = IOException("Permission revoked")

        val result = useCase(uri)

        assertThat(result).isInstanceOf(ImportResult.StorageError::class.java)
        assertThat(fakeStorage.tempFiles).isEmpty()
        assertThat(fakeDao.currentBooks).isEmpty()
    }

    private fun validFb2Xml(withCover: Boolean = false): String {
        val coverData = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4))
        val coverTag = if (withCover) """<coverpage><image l:href="#cover.jpg"/></coverpage>""" else ""
        val binaryTag = if (withCover) """<binary id="cover.jpg">$coverData</binary>""" else ""
        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns:l="http://www.w3.org/1999/xlink">
              <description>
                <title-info>
                  <author><first-name>Mark</first-name><last-name>Twain</last-name></author>
                  <book-title>Tom Sawyer</book-title>
                  $coverTag
                </title-info>
              </description>
              <body><section><p>Story body</p></section></body>
              $binaryTag
            </FictionBook>
        """.trimIndent()
    }
}
