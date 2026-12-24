package com.example.pagekeeper.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Query("SELECT * FROM books ORDER BY date_added DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE is_favorite = 1 ORDER BY date_added DESC")
    fun observeFavorites(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE is_finished = 1 ORDER BY date_added DESC")
    fun observeFinished(): Flow<List<BookEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM books WHERE content_hash = :hash)")
    suspend fun existsByContentHash(hash: String): Boolean

    @Query("SELECT * FROM books WHERE id IN (:ids)")
    suspend fun getByIds(ids: Set<String>): List<BookEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: BookEntity)

    @Query("UPDATE books SET is_favorite = :isFavorite WHERE id IN (:ids)")
    suspend fun setFavorite(ids: Set<String>, isFavorite: Boolean)

    @Query("UPDATE books SET is_favorite = NOT is_favorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    @Query("UPDATE books SET is_finished = NOT is_finished WHERE id = :id")
    suspend fun toggleFinished(id: String)

    @Query("DELETE FROM books WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: Set<String>)
}
