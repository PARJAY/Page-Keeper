package com.example.pagekeeper.domain.fb2

import java.io.InputStream

interface Fb2MetadataParser {
    fun parse(inputStream: InputStream): Fb2ParseResult
}
