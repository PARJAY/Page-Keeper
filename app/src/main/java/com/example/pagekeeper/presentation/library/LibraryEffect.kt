package com.example.pagekeeper.presentation.library

enum class LibraryMessage {
    DUPLICATE_BOOK,
    PARSE_ERROR,
    STORAGE_ERROR,
    SHARE_FAILED,
}

sealed interface LibraryEffect {
    data class LaunchShareSheet(val shareUris: List<String>) : LibraryEffect
    data class ShowMessage(val message: LibraryMessage) : LibraryEffect
}
