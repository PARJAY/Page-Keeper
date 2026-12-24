package com.example.pagekeeper.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookDaoTest {

    private lateinit var database: PageKeeperDatabase
    private lateinit var bookDao: BookDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PageKeeperDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        bookDao = database.bookDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // T3.8: observeAll orders newest-first (date_added DESC) & UNIQUE(content_hash) aborts duplicates
    @Test
    fun observeAll_emitsNewestFirstAndRejectsDuplicateContentHash() = runTest {
        bookDao.insert(sampleEntity(id = "1", hash = "h1", dateAdded = 100L))
        bookDao.insert(sampleEntity(id = "2", hash = "h2", dateAdded = 300L))
        bookDao.insert(sampleEntity(id = "3", hash = "h3", dateAdded = 200L))

        bookDao.observeAll().test {
            assertThat(awaitItem().map { it.id }).containsExactly("2", "3", "1").inOrder()
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(bookDao.existsByContentHash("h2")).isTrue()
        assertThat(bookDao.existsByContentHash("missing")).isFalse()

        var duplicateThrew = false
        try {
            bookDao.insert(sampleEntity(id = "dup", hash = "h1", dateAdded = 400L))
        } catch (_: SQLiteConstraintException) {
            duplicateThrew = true
        }
        assertThat(duplicateThrew).isTrue()
    }

    // T3.9: Favorites and Finished queries reflect toggles and allow overlap
    @Test
    fun observeFavoritesAndFinished_supportOverlapAndReactiveToggles() = runTest {
        bookDao.insert(sampleEntity(id = "1", hash = "h1", dateAdded = 100L))
        bookDao.insert(sampleEntity(id = "2", hash = "h2", dateAdded = 200L))

        bookDao.toggleFavorite("1")
        bookDao.toggleFinished("1")
        bookDao.setFavorite(setOf("2"), isFavorite = true)

        bookDao.observeFavorites().test {
            assertThat(awaitItem().map { it.id }).containsExactly("2", "1").inOrder()
            cancelAndIgnoreRemainingEvents()
        }
        bookDao.observeFinished().test {
            assertThat(awaitItem().map { it.id }).containsExactly("1")
            cancelAndIgnoreRemainingEvents()
        }

        bookDao.deleteByIds(setOf("1"))
        assertThat(bookDao.getByIds(setOf("1", "2")).map { it.id }).containsExactly("2")
    }

    private fun sampleEntity(id: String, hash: String, dateAdded: Long) = BookEntity(
        id = id,
        contentHash = hash,
        title = "Book $id",
        author = "Author $id",
        filePath = "books/$id.fb2",
        coverPath = null,
        dateAdded = dateAdded,
    )
}
