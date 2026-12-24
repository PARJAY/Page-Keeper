package com.example.pagekeeper.data.repository

import com.example.pagekeeper.data.local.BookDao
import com.example.pagekeeper.data.local.toDomain
import com.example.pagekeeper.data.local.toEntity
import com.example.pagekeeper.di.IoDispatcher
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.domain.repository.BookRepository
import com.example.pagekeeper.domain.storage.BookFileStorage
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BookRepositoryImpl @Inject constructor(
    private val bookDao: BookDao,
    private val fileStorage: BookFileStorage,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BookRepository {

    override fun observeBooks(filter: BookFilter): Flow<List<Book>> {
        val entitiesFlow = when (filter) {
            BookFilter.ALL -> bookDao.observeAll()
            BookFilter.FAVORITES -> bookDao.observeFavorites()
            BookFilter.FINISHED -> bookDao.observeFinished()
        }
        return entitiesFlow.map { entities ->
            entities.map { entity -> entity.toDomain(fileStorage::resolveAbsolutePath) }
        }
    }

    override suspend fun existsByContentHash(contentHash: String): Boolean = withContext(ioDispatcher) {
        bookDao.existsByContentHash(contentHash)
    }

    override suspend fun insertBook(book: Book, contentHash: String) = withContext(ioDispatcher) {
        bookDao.insert(book.toEntity(contentHash))
    }

    override suspend fun toggleFavorite(bookId: String) = withContext(ioDispatcher) {
        bookDao.toggleFavorite(bookId)
    }

    override suspend fun toggleFinished(bookId: String) = withContext(ioDispatcher) {
        bookDao.toggleFinished(bookId)
    }

    override suspend fun markFavorites(bookIds: Set<String>) = withContext(ioDispatcher) {
        if (bookIds.isEmpty()) return@withContext
        bookDao.setFavorite(bookIds, isFavorite = true)
    }

    override suspend fun deleteBooks(bookIds: Set<String>) = withContext(ioDispatcher) {
        if (bookIds.isEmpty()) return@withContext
        val toDelete = bookDao.getByIds(bookIds)
        bookDao.deleteByIds(bookIds)
        toDelete.forEach { entity ->
            fileStorage.deleteBookFiles(
                filePath = entity.filePath,
                coverPath = entity.coverPath,
            )
        }
    }

    override suspend fun getShareUris(bookIds: List<String>): List<String> = withContext(ioDispatcher) {
        if (bookIds.isEmpty()) return@withContext emptyList()
        val entitiesById = bookDao.getByIds(bookIds.toSet()).associateBy { it.id }
        bookIds.mapNotNull { id ->
            entitiesById[id]?.let { entity -> fileStorage.getShareUri(entity.filePath) }
        }
    }
}
