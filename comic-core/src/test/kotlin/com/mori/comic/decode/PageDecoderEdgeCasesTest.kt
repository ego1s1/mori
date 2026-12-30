package com.mori.comic.decode

import android.graphics.Rect
import com.mori.comic.DecodeException
import com.mori.comic.model.DecodeOptions
import com.mori.comic.model.MediaType
import com.mori.comic.testutil.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PageDecoderEdgeCasesTest {

    private val decoder = PageDecoder()

    @Test
    fun regionFullyOutsideImageIsDecodeException() {
        assertThrows(DecodeException::class.java) {
            decoder.decodeRegion(
                Fixtures.Images.landscapeJpg(),
                MediaType.JPEG,
                Rect(5000, 5000, 6000, 6000),
                DecodeOptions(),
            )
        }
    }

    @Test
    fun emptyRegionIsDecodeException() {
        assertThrows(DecodeException::class.java) {
            decoder.decodeRegion(
                Fixtures.Images.landscapeJpg(),
                MediaType.JPEG,
                Rect(10, 10, 10, 20),
                DecodeOptions(),
            )
        }
    }

    @Test
    fun regionWithNegativeOriginClampsToImageBounds() {
        val page = decoder.decodeRegion(
            Fixtures.Images.landscapeJpg(),
            MediaType.JPEG,
            Rect(-50, -50, 100, 100),
            DecodeOptions(),
        )
        assertEquals(Rect(0, 0, 100, 100), page.sampleRect)
        assertEquals(100, page.bitmap.width)
        assertEquals(100, page.bitmap.height)
        page.bitmap.recycle()
    }

    @Test
    fun regionDecodeOfEmptyBytesIsDecodeException() {
        assertThrows(DecodeException::class.java) {
            decoder.decodeRegion(byteArrayOf(), MediaType.JPEG, Rect(0, 0, 10, 10), DecodeOptions())
        }
    }

    @Test
    fun regionDecodeWithPreProbedDimensionsRefusesOutsideRegion() {
        val dimensions = decoder.readDimensions(Fixtures.Images.landscapeJpg(), MediaType.JPEG)
        assertThrows(DecodeException::class.java) {
            decoder.decodeRegion(
                Fixtures.Images.landscapeJpg(),
                MediaType.JPEG,
                Rect(5000, 0, 6000, 100),
                DecodeOptions(),
                dimensions,
            )
        }
    }
}
