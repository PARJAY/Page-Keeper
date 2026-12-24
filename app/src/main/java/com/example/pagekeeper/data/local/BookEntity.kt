package com.example.pagekeeper.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pagekeeper.domain.model.Book

@Entity(
    tableName = "books",
    indices = [Index(value = ["content_hash"], unique = true)],
)
data class BookEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "content_hash") val contentHash: String,
    val title: String,
    val author: String,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "cover_path") val coverPath: String?,
    @ColumnInfo(name = "date_added") val dateAdded: Long,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @ColumnInfo(name = "is_finished") val isFinished: Boolean = false,
)

fun BookEntity.toDomain(resolveAbsolutePath: (String) -> String): Book = Book(
    id = id,
    title = title,
    author = author,
    filePath = filePath,
    coverPath = coverPath?.let(resolveAbsolutePath),
    dateAdded = dateAdded,
    isFavorite = isFavorite,
    isFinished = isFinished,
)

fun Book.toEntity(contentHash: String): BookEntity = BookEntity(
    id = id,
    contentHash = contentHash,
    title = title,
    author = author,
    filePath = filePath,
    coverPath = coverPath,
    dateAdded = dateAdded,
    isFavorite = isFavorite,
    isFinished = isFinished,
)
