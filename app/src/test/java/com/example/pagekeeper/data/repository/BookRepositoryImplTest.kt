package com.example.pagekeeper.data.repository

import app.cash.turbine.test
import com.example.pagekeeper.data.local.BookEntity
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.testing.FakeBookDao
import com.example.pagekeeper.testing.FakeBookFileStorage
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class BookRepositoryImplTest {

    private lateinit var fakeDao: FakeBookDao
    private lateinit var fakeStorage: FakeBookFileStorage
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: BookRepositoryImpl

    @Before
    fun setUp() {
        fakeDao = FakeBookDao()
        fakeStorage = FakeBookFileStorage()
        repository = BookRepositoryImpl(
            bookDao = fakeDao,
            fileStorage = fakeStorage,
            ioDispatcher = testDispatcher,
        )
    }

    @Test
    fun observeBooks_emitsNewestFirstAndResolvesAbsoluteCoverPaths() = runTest(testDispatcher) {
        fakeDao.insert(entity(id = "old", dateAdded = 100L, coverPath = null))
        fakeDao.insert(entity(id = "new", dateAdded = 200L, coverPath = "covers/new.img"))

        repository.observeBooks(BookFilter.ALL).test {
            val books = awaitItem()
            assertThat(books.map { it.id }).containsExactly("new", "old").inOrder()
            assertThat(books.first().coverPath).isEqualTo("/fake/files/covers/new.img")
            assertThat(books.last().coverPath).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleFavoriteAndFinished_bookAppearsInBothFiltersWhenBothActive() = runTest(testDispatcher) {
        fakeDao.insert(entity(id = "b1", dateAdded = 100L))

        repository.toggleFavorite("b1")
        repository.toggleFinished("b1")

        repository.observeBooks(BookFilter.FAVORITES).test {
            assertThat(awaitItem().map { it.id }).containsExactly("b1")
            cancelAndIgnoreRemainingEvents()
        }
        repository.observeBooks(BookFilter.FINISHED).test {
            assertThat(awaitItem().map { it.id }).containsExactly("b1")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun markFavorites_marksAllSelectedBooksFavorite() = runTest(testDispatcher) {
        fakeDao.insert(entity(id = "b1", dateAdded = 100L, isFavorite = false))
        fakeDao.insert(entity(id = "b2", dateAdded = 200L, isFavorite = false))
        fakeDao.insert(entity(id = "b3", dateAdded = 300L, isFavorite = false))

        repository.markFavorites(setOf("b1", "b3"))

        repository.observeBooks(BookFilter.FAVORITES).test {
            assertThat(awaitItem().map { it.id }).containsExactly("b3", "b1").inOrder()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // T3.7: Delete single or multiple books deletes DB rows AND physical .fb2 + cover files
    @Test
    fun deleteBooks_removesDbRowsAndPhysicalBookAndCoverFiles() = runTest(testDispatcher) {
        fakeDao.insert(entity(id = "b1", dateAdded = 100L, coverPath = "covers/b1.img"))
        fakeDao.insert(entity(id = "b2", dateAdded = 200L, coverPath = null))
        fakeDao.insert(entity(id = "b3", dateAdded = 300L, coverPath = "covers/b3.img"))

        fakeStorage.storedFiles["books/b1.fb2"] = byteArrayOf(1)
        fakeStorage.storedFiles["covers/b1.img"] = byteArrayOf(2)
        fakeStorage.storedFiles["books/b2.fb2"] = byteArrayOf(3)
        fakeStorage.storedFiles["books/b3.fb2"] = byteArrayOf(4)
        fakeStorage.storedFiles["covers/b3.img"] = byteArrayOf(5)

        repository.deleteBooks(setOf("b1", "b2"))

        assertThat(fakeDao.currentBooks.map { it.id }).containsExactly("b3")
        assertThat(fakeStorage.storedFiles.keys).containsExactly("books/b3.fb2", "covers/b3.img")
    }

    @Test
    fun getShareUris_returnsFileProviderUrisInRequestedOrderAndSkipsMissingFiles() = runTest(testDispatcher) {
        fakeDao.insert(entity(id = "b1", dateAdded = 100L))
        fakeDao.insert(entity(id = "b2", dateAdded = 200L))
        fakeDao.insert(entity(id = "b3", dateAdded = 300L))
        fakeStorage.storedFiles["books/b1.fb2"] = byteArrayOf(1)
        fakeStorage.storedFiles["books/b3.fb2"] = byteArrayOf(3)

        val uris = repository.getShareUris(listOf("b3", "b2", "b1"))

        assertThat(uris).containsExactly(
            "content://com.example.pagekeeper.fileprovider/books/b3.fb2",
            "content://com.example.pagekeeper.fileprovider/books/b1.fb2",
        ).inOrder()
    }

    private fun entity(
        id: String,
        dateAdded: Long,
        coverPath: String? = null,
        isFavorite: Boolean = false,
        isFinished: Boolean = false,
    ) = BookEntity(
        id = id,
        contentHash = "hash-$id",
        title = "Title $id",
        author = "Author $id",
        filePath = "books/$id.fb2",
        coverPath = coverPath,
        dateAdded = dateAdded,
        isFavorite = isFavorite,
        isFinished = isFinished,
    )
}
