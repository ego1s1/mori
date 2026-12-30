package com.mori.comic.metadata

import com.mori.comic.model.ComicMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream

class ComicInfoParserEdgeCasesTest {

    private fun parse(xml: String): ComicMetadata =
        ComicInfoParser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

    @Test
    fun overflowingNumericValuesAreNull() {
        val meta = parse(
            "<ComicInfo><Year>999999999999</Year><Volume>999999999999</Volume>" +
                "<PageCount>2147483648</PageCount></ComicInfo>",
        )
        assertNull(meta.year)
        assertNull(meta.volume)
        assertNull(meta.pageCount)
    }

    @Test
    fun duplicateElementsKeepTheLastValue() {
        val meta = parse("<ComicInfo><Title>First</Title><Title>Second</Title></ComicInfo>")
        assertEquals("Second", meta.title)
        assertEquals("Second", meta.raw["Title"])
    }

    @Test
    fun nestedElementsAreNotReadAsTopLevelFields() {
        val meta = parse(
            "<ComicInfo><Wrap><Title>Nested</Title></Wrap><Series>Top</Series></ComicInfo>",
        )
        assertNull(meta.title)
        assertEquals("Top", meta.series)
        assertEquals("Nested", meta.raw["Wrap"])
    }

    @Test
    fun mangaAcceptsNumericAndSingleLetterVariantsCaseInsensitively() {
        assertEquals(true, parse("<ComicInfo><Manga>1</Manga></ComicInfo>").manga)
        assertEquals(true, parse("<ComicInfo><Manga>Y</Manga></ComicInfo>").manga)
        assertEquals(false, parse("<ComicInfo><Manga>n</Manga></ComicInfo>").manga)
        assertEquals(false, parse("<ComicInfo><Manga>FALSE</Manga></ComicInfo>").manga)
    }

    @Test
    fun emptyLanguageIsoFallsBackToLegacyLanguage() {
        val meta = parse(
            "<ComicInfo><LanguageISO></LanguageISO><Language>jp</Language></ComicInfo>",
        )
        assertEquals("jp", meta.language)
    }

    @Test
    fun valuesAreTrimmedAndCdataAndEntitiesAreDecoded() {
        val meta = parse(
            "<ComicInfo><Title>  Padded Title  </Title>" +
                "<Summary><![CDATA[A <raw> summary]]> &amp; more</Summary></ComicInfo>",
        )
        assertEquals("Padded Title", meta.title)
        assertEquals("A <raw> summary & more", meta.summary)
    }

    @Test
    fun emptyStreamYieldsEmptyMetadata() {
        assertEquals(ComicMetadata(), ComicInfoParser.parse(ByteArrayInputStream(byteArrayOf())))
    }
}
