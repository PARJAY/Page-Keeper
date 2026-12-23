package com.example.pagekeeper.core.fb2

import java.io.IOException
import java.io.InputStream
import java.util.Base64
import javax.inject.Inject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

class XmlPullFb2MetadataParser internal constructor(
    private val parserFactory: () -> XmlPullParser,
) : Fb2MetadataParser {

    @Inject
    constructor() : this(
        parserFactory = {
            XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = true
            }.newPullParser()
        },
    )

    override fun parse(inputStream: InputStream): Fb2ParseResult {
        return try {
            val parser = parserFactory()
            parser.setInput(inputStream, null)

            var eventType = parser.next()
            while (eventType != XmlPullParser.START_TAG && eventType != XmlPullParser.END_DOCUMENT) {
                eventType = parser.next()
            }

            if (eventType != XmlPullParser.START_TAG ||
                !parser.name.equals(TAG_FICTION_BOOK, ignoreCase = true)
            ) {
                return Fb2ParseResult.MalformedXml("Missing <FictionBook> root element")
            }

            var titleInfo = TitleInfo()
            var coverBytes: ByteArray? = null
            var descriptionParsed = false

            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue

                when (parser.name.lowercase()) {
                    TAG_DESCRIPTION -> {
                        titleInfo = parseDescription(parser)
                        descriptionParsed = true
                        if (titleInfo.coverImageId == null) {
                            break
                        }
                    }

                    TAG_BINARY -> {
                        val targetCoverId = titleInfo.coverImageId
                        val binaryId = parser.getAttributeValue(null, ATTR_ID)?.trim()
                        if (targetCoverId != null && binaryId == targetCoverId) {
                            coverBytes = decodeBase64Safely(readElementText(parser))
                            break
                        } else {
                            skipSubtree(parser)
                        }
                    }

                    else -> skipSubtree(parser)
                }

                if (descriptionParsed && titleInfo.coverImageId == null) {
                    break
                }
            }

            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = titleInfo.title,
                    author = titleInfo.author,
                    coverBytes = coverBytes,
                ),
            )
        } catch (e: XmlPullParserException) {
            Fb2ParseResult.MalformedXml(e.message ?: "Malformed FB2 XML")
        } catch (e: IOException) {
            Fb2ParseResult.MalformedXml(e.message ?: "Failed to read FB2 stream")
        }
    }

    private fun parseDescription(parser: XmlPullParser): TitleInfo {
        var result = TitleInfo()
        val descriptionDepth = parser.depth
        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unclosed <description> element")
                XmlPullParser.END_TAG -> if (parser.depth == descriptionDepth) return result
                XmlPullParser.START_TAG -> {
                    if (parser.name.equals(TAG_TITLE_INFO, ignoreCase = true)) {
                        result = parseTitleInfo(parser)
                    } else {
                        skipSubtree(parser)
                    }
                }
            }
        }
    }

    private fun parseTitleInfo(parser: XmlPullParser): TitleInfo {
        var title: String? = null
        val authors = mutableListOf<String>()
        var coverImageId: String? = null
        val titleInfoDepth = parser.depth

        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unclosed <title-info> element")
                XmlPullParser.END_TAG -> if (parser.depth == titleInfoDepth) {
                    return TitleInfo(
                        title = title,
                        author = authors.takeIf { it.isNotEmpty() }?.joinToString(", "),
                        coverImageId = coverImageId,
                    )
                }

                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    TAG_BOOK_TITLE -> {
                        val parsed = normalizeWhitespace(readElementText(parser))
                        if (parsed.isNotEmpty() && title == null) {
                            title = parsed
                        }
                    }

                    TAG_AUTHOR -> {
                        parseAuthor(parser)?.let(authors::add)
                    }

                    TAG_COVERPAGE -> {
                        if (coverImageId == null) {
                            coverImageId = parseCoverImageId(parser)
                        } else {
                            skipSubtree(parser)
                        }
                    }

                    else -> skipSubtree(parser)
                }
            }
        }
    }

    private fun parseAuthor(parser: XmlPullParser): String? {
        var firstName: String? = null
        var middleName: String? = null
        var lastName: String? = null
        var nickname: String? = null
        val authorDepth = parser.depth

        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unclosed <author> element")
                XmlPullParser.END_TAG -> if (parser.depth == authorDepth) break
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    TAG_FIRST_NAME -> firstName = normalizeWhitespace(readElementText(parser))
                    TAG_MIDDLE_NAME -> middleName = normalizeWhitespace(readElementText(parser))
                    TAG_LAST_NAME -> lastName = normalizeWhitespace(readElementText(parser))
                    TAG_NICKNAME -> nickname = normalizeWhitespace(readElementText(parser))
                    else -> skipSubtree(parser)
                }
            }
        }

        val fullName = listOfNotNull(firstName, middleName, lastName)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return when {
            fullName.isNotEmpty() -> fullName
            !nickname.isNullOrEmpty() -> nickname
            else -> null
        }
    }

    private fun parseCoverImageId(parser: XmlPullParser): String? {
        var imageId: String? = null
        val coverDepth = parser.depth

        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unclosed <coverpage> element")
                XmlPullParser.END_TAG -> if (parser.depth == coverDepth) return imageId
                XmlPullParser.START_TAG -> {
                    if (parser.name.equals(TAG_IMAGE, ignoreCase = true) && imageId == null) {
                        imageId = findHrefAttribute(parser)?.removePrefix("#")?.trim()?.ifEmpty { null }
                    }
                    skipSubtree(parser)
                }
            }
        }
    }

    private fun findHrefAttribute(parser: XmlPullParser): String? {
        for (i in 0 until parser.attributeCount) {
            val attrName = parser.getAttributeName(i)
            if (attrName.equals(ATTR_HREF, ignoreCase = true) ||
                attrName.endsWith(":$ATTR_HREF", ignoreCase = true)
            ) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun readElementText(parser: XmlPullParser): String {
        val builder = StringBuilder()
        val startDepth = parser.depth
        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unexpected end of document")
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> builder.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.depth == startDepth) return builder.toString()
            }
        }
    }

    private fun skipSubtree(parser: XmlPullParser) {
        if (parser.eventType != XmlPullParser.START_TAG) return
        var depth = 1
        while (depth != 0) {
            when (parser.next()) {
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unexpected end of document")
            }
        }
    }

    private fun decodeBase64Safely(raw: String): ByteArray? {
        val compacted = raw.replace(WHITESPACE_REGEX, "")
        if (compacted.isEmpty()) return null
        return try {
            Base64.getDecoder().decode(compacted).takeIf { it.isNotEmpty() }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun normalizeWhitespace(value: String): String =
        value.trim().replace(WHITESPACE_REGEX, " ")

    private data class TitleInfo(
        val title: String? = null,
        val author: String? = null,
        val coverImageId: String? = null,
    )

    private companion object {
        const val TAG_FICTION_BOOK = "FictionBook"
        const val TAG_DESCRIPTION = "description"
        const val TAG_TITLE_INFO = "title-info"
        const val TAG_BOOK_TITLE = "book-title"
        const val TAG_AUTHOR = "author"
        const val TAG_FIRST_NAME = "first-name"
        const val TAG_MIDDLE_NAME = "middle-name"
        const val TAG_LAST_NAME = "last-name"
        const val TAG_NICKNAME = "nickname"
        const val TAG_COVERPAGE = "coverpage"
        const val TAG_IMAGE = "image"
        const val TAG_BINARY = "binary"
        const val ATTR_ID = "id"
        const val ATTR_HREF = "href"
        val WHITESPACE_REGEX = Regex("\\s+")
    }
}
