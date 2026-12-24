package com.example.pagekeeper.domain.model

sealed interface ImportResult {
    data class Success(val bookId: String) : ImportResult
    data object UnsupportedFormat : ImportResult
    data object DuplicateBook : ImportResult
    data class ParseError(val reason: String) : ImportResult
    data class StorageError(val reason: String) : ImportResult
}
