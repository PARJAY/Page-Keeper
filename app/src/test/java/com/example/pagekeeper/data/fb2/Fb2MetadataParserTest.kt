package com.example.pagekeeper.data.fb2

import com.example.pagekeeper.domain.fb2.Fb2Metadata
import com.example.pagekeeper.domain.fb2.Fb2MetadataParser
import com.example.pagekeeper.domain.fb2.Fb2ParseResult
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Base64
import org.junit.Test
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser

class Fb2MetadataParserTest {

    private val parser: Fb2MetadataParser = XmlPullFb2MetadataParser {
        KXmlParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        }
    }

    // T2.1: Standard valid UTF-8 .fb2 with title, single author, and cover
    @Test
    fun parse_validUtf8Fb2WithCover_extractsTitleAuthorAndCoverBytes() {
        val coverData = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x01, 0x02)
        val encodedCover = Base64.getEncoder().encodeToString(coverData)
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0"
                         xmlns:l="http://www.w3.org/1999/xlink">
              <description>
                <title-info>
                  <author>
                    <first-name>Mark</first-name>
                    <last-name>Twain</last-name>
                  </author>
                  <book-title>The Adventures of Tom Sawyer</book-title>
                  <coverpage><image l:href="#cover.jpg"/></coverpage>
                </title-info>
                <document-info>
                  <author><nickname>ScannerUser123</nickname></author>
                </document-info>
              </description>
              <body>
                <section><p>Chapter 1 text should be skipped.</p></section>
              </body>
              <binary id="other.png" content-type="image/png">AAAA</binary>
              <binary id="cover.jpg" content-type="image/jpeg">
                $encodedCover
              </binary>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream(Charsets.UTF_8))

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = "The Adventures of Tom Sawyer",
                    author = "Mark Twain",
                    coverBytes = coverData,
                ),
            ),
        )
    }

    // T2.2: Multiple <author> tags, <middle-name>, and <nickname> fallback
    @Test
    fun parse_multipleAuthorsWithMiddleNameAndNickname_joinsInOrder() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook>
              <description>
                <title-info>
                  <author>
                    <first-name>J.R.R.</first-name>
                    <middle-name>Reuel</middle-name>
                    <last-name>Tolkien</last-name>
                  </author>
                  <author>
                    <nickname>AnonymousEditor</nickname>
                  </author>
                  <author></author>
                  <book-title>  The   Fellowship   of the Ring  </book-title>
                </title-info>
              </description>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = "The Fellowship of the Ring",
                    author = "J.R.R. Reuel Tolkien, AnonymousEditor",
                    coverBytes = null,
                ),
            ),
        )
    }

    // T2.3: Non-UTF-8 encoding (windows-1251 Cyrillic book)
    @Test
    fun parse_windows1251CyrillicFb2_autoDetectsEncodingAndDecodesText() {
        val xml = """
            <?xml version="1.0" encoding="windows-1251"?>
            <FictionBook>
              <description>
                <title-info>
                  <author>
                    <first-name>Фёдор</first-name>
                    <last-name>Достоевский</last-name>
                  </author>
                  <book-title>Преступление и наказание</book-title>
                </title-info>
              </description>
            </FictionBook>
        """.trimIndent()
        val cp1251Bytes = xml.toByteArray(Charset.forName("windows-1251"))

        val result = parser.parse(ByteArrayInputStream(cp1251Bytes))

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = "Преступление и наказание",
                    author = "Фёдор Достоевский",
                    coverBytes = null,
                ),
            ),
        )
    }

    // T2.4: Namespace-agnostic cover link (xlink:href and plain href) + skips nested <body>
    @Test
    fun parse_xlinkHrefAndPlainHref_skipsBodyAndFindsTrailingBinaryCover() {
        val coverData = byteArrayOf(10, 20, 30, 40)
        val encoded = Base64.getEncoder().encodeToString(coverData)
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns:xlink="http://www.w3.org/1999/xlink">
              <description>
                <title-info>
                  <book-title>Plain Href Book</book-title>
                  <coverpage><image xlink:href="#img_01"/></coverpage>
                </title-info>
              </description>
              <body>
                <section>
                  <section><title><p>Nested</p></title><p>Deep body content</p></section>
                </section>
              </body>
              <binary id="img_01" content-type="image/png">$encoded</binary>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = "Plain Href Book",
                    author = null,
                    coverBytes = coverData,
                ),
            ),
        )
    }

    // T2.5: No <coverpage> stops immediately after </description> without reading <body>
    @Test
    fun parse_withoutCoverpage_stopsAfterDescriptionAndDoesNotParseBody() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook>
              <description>
                <title-info>
                  <book-title>No Cover Book</book-title>
                  <author><first-name>Terry</first-name><last-name>Pratchett</last-name></author>
                </title-info>
              </description>
              <body><unclosed-body-tag-never-reached>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(
                    title = "No Cover Book",
                    author = "Terry Pratchett",
                    coverBytes = null,
                ),
            ),
        )
    }

    // T2.6: Missing <book-title> and missing <author> return null for downstream fallbacks
    @Test
    fun parse_missingTitleAndAuthor_returnsNullFieldsForFallbacks() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook>
              <description>
                <title-info>
                  <lang>en</lang>
                </title-info>
              </description>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(title = null, author = null, coverBytes = null),
            ),
        )
    }

    // T2.7: Corrupt Base64 or missing <binary> returns Success with coverBytes = null
    @Test
    fun parse_corruptCoverBase64_returnsSuccessWithNullCover() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns:l="http://www.w3.org/1999/xlink">
              <description>
                <title-info>
                  <book-title>Broken Cover Book</book-title>
                  <coverpage><image l:href="#bad_cover"/></coverpage>
                </title-info>
              </description>
              <body><section><p>Text</p></section></body>
              <binary id="bad_cover">%%%NOT_VALID_BASE64%%%</binary>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(title = "Broken Cover Book", author = null, coverBytes = null),
            ),
        )
    }

    @Test
    fun parse_missingReferencedBinary_returnsSuccessWithNullCover() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns:l="http://www.w3.org/1999/xlink">
              <description>
                <title-info>
                  <book-title>Missing Binary</book-title>
                  <coverpage><image l:href="#ghost.jpg"/></coverpage>
                </title-info>
              </description>
              <body><section><p>Text</p></section></body>
            </FictionBook>
        """.trimIndent()

        val result = parser.parse(xml.byteInputStream())

        assertThat(result).isEqualTo(
            Fb2ParseResult.Success(
                Fb2Metadata(title = "Missing Binary", author = null, coverBytes = null),
            ),
        )
    }

    // T2.8: Empty stream, truncated XML, non-XML garbage, and non-FictionBook root
    @Test
    fun parse_emptyStream_returnsMalformedXml() {
        val result = parser.parse(ByteArrayInputStream(ByteArray(0)))
        assertThat(result).isInstanceOf(Fb2ParseResult.MalformedXml::class.java)
    }

    @Test
    fun parse_nonXmlGarbage_returnsMalformedXml() {
        val result = parser.parse("not xml at all %PDF-1.7".byteInputStream())
        assertThat(result).isInstanceOf(Fb2ParseResult.MalformedXml::class.java)
    }

    @Test
    fun parse_truncatedDescription_returnsMalformedXml() {
        val xml = """<FictionBook><description><title-info><book-title>Truncated"""
        val result = parser.parse(xml.byteInputStream())
        assertThat(result).isInstanceOf(Fb2ParseResult.MalformedXml::class.java)
    }

    @Test
    fun parse_nonFictionBookXmlRoot_returnsMalformedXml() {
        val xml = """<?xml version="1.0"?><html lang="en"><body>Hello</body></html>"""
        val result = parser.parse(xml.byteInputStream())
        assertThat(result).isInstanceOf(Fb2ParseResult.MalformedXml::class.java)
    }

    @Test
    fun parse_ioErrorDuringRead_returnsMalformedXml() {
        val failingStream = object : InputStream() {
            override fun read(): Int = throw java.io.IOException("Simulated disk error")
        }
        val result = parser.parse(failingStream)
        assertThat(result).isInstanceOf(Fb2ParseResult.MalformedXml::class.java)
    }
}
