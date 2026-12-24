package com.example.pagekeeper.domain.fb2

sealed interface Fb2ParseResult {
    data class Success(val metadata: Fb2Metadata) : Fb2ParseResult
    data class MalformedXml(val reason: String) : Fb2ParseResult
}
