package com.example.pagekeeper.presentation.library

import com.example.pagekeeper.domain.model.Book

internal fun previewBook(
    id: String = "b1",
    title: String = "The Adventures of Tom Sawyer",
    author: String = "Mark Twain",
    coverPath: String? = null,
    dateAdded: Long = 1_000L,
    isFavorite: Boolean = false,
    isFinished: Boolean = false,
): Book = Book(
    id = id,
    title = title,
    author = author,
    filePath = "books/$id.fb2",
    coverPath = coverPath,
    dateAdded = dateAdded,
    isFavorite = isFavorite,
    isFinished = isFinished,
)

internal val previewBookList: List<Book> = listOf(
    previewBook(
        id = "1",
        title = "The Adventures of Tom Sawyer",
        author = "Mark Twain",
        dateAdded = 300L,
        isFavorite = true,
    ),
    previewBook(
        id = "2",
        title = "The Fellowship of the Ring (Book 1) (Illustrated Edition)",
        author = "J.R.R. Tolkien",
        dateAdded = 200L,
        isFinished = true,
    ),
    previewBook(
        id = "3",
        title = "The Light Fantastic",
        author = "Terry Pratchett",
        dateAdded = 100L,
    ),
)
