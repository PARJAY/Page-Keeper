package com.example.pagekeeper.core.fb2

import java.io.InputStream

interface Fb2MetadataParser {
    fun parse(inputStream: InputStream): Fb2ParseResult
}
