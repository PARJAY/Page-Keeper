package com.example.pagekeeper.domain.model

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val filePath: String,
    val coverPath: String?,
    val dateAdded: Long,
    val isFavorite: Boolean,
    val isFinished: Boolean,
)
