package com.example.pagekeeper.testing

import com.example.pagekeeper.data.local.BookDao
import com.example.pagekeeper.data.local.BookEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeBookDao : BookDao {

    private val books = MutableStateFlow<List<BookEntity>>(emptyList())

    var insertFailure: Exception? = null

    val currentBooks: List<BookEntity>
        get() = books.value

    override fun observeAll(): Flow<List<BookEntity>> =
        books.map { list -> list.sortedByDescending { it.dateAdded } }

    override fun observeFavorites(): Flow<List<BookEntity>> =
        books.map { list -> list.filter { it.isFavorite }.sortedByDescending { it.dateAdded } }

    override fun observeFinished(): Flow<List<BookEntity>> =
        books.map { list -> list.filter { it.isFinished }.sortedByDescending { it.dateAdded } }

    override suspend fun existsByContentHash(hash: String): Boolean =
        books.value.any { it.contentHash == hash }

    override suspend fun getByIds(ids: Set<String>): List<BookEntity> =
        books.value.filter { it.id in ids }

    override suspend fun insert(entity: BookEntity) {
        insertFailure?.let { throw it }
        if (books.value.any { it.contentHash == entity.contentHash }) {
            throw IllegalStateException("UNIQUE constraint failed: books.content_hash")
        }
        books.update { current -> current + entity }
    }

    override suspend fun setFavorite(ids: Set<String>, isFavorite: Boolean) {
        books.update { current ->
            current.map { entity ->
                if (entity.id in ids) entity.copy(isFavorite = isFavorite) else entity
            }
        }
    }

    override suspend fun toggleFavorite(id: String) {
        books.update { current ->
            current.map { entity ->
                if (entity.id == id) entity.copy(isFavorite = !entity.isFavorite) else entity
            }
        }
    }

    override suspend fun toggleFinished(id: String) {
        books.update { current ->
            current.map { entity ->
                if (entity.id == id) entity.copy(isFinished = !entity.isFinished) else entity
            }
        }
    }

    override suspend fun deleteByIds(ids: Set<String>) {
        books.update { current -> current.filterNot { it.id in ids } }
    }
}
