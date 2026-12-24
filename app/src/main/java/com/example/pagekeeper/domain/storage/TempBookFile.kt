package com.example.pagekeeper.domain.storage

data class TempBookFile(val path: String)

data class TempFileWithHash(
    val tempFile: TempBookFile,
    val contentHash: String,
)
