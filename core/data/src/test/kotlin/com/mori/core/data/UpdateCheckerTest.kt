package com.mori.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private val releaseBody = """
        {
          "url": "https://api.github.com/repos/ego1s1/mori/releases/1",
          "html_url": "https://github.com/ego1s1/mori/releases/tag/v0.7.0",
          "tag_name": "v0.7.0",
          "assets": [
            {
              "name": "mori-v0.7.0.apk",
              "browser_download_url": "https://github.com/ego1s1/mori/releases/download/v0.7.0/mori-v0.7.0.apk"
            },
            {
              "name": "mori-v0.7.0.aab",
              "browser_download_url": "https://github.com/ego1s1/mori/releases/download/v0.7.0/mori-v0.7.0.aab"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parseExtractsVersionPageAndFirstApk() {
        val release = UpdateChecker.parseLatestRelease(releaseBody)
        assertEquals("0.7.0", release?.version)
        assertEquals(
            "https://github.com/ego1s1/mori/releases/tag/v0.7.0",
            release?.htmlUrl,
        )
        assertEquals(
            "https://github.com/ego1s1/mori/releases/download/v0.7.0/mori-v0.7.0.apk",
            release?.apkUrl,
        )
    }

    @Test
    fun parseFallsBackToTagUrlAndNullApk() {
        val body = """{"tag_name":"v1.0.0"}"""
        val release = UpdateChecker.parseLatestRelease(body)
        assertEquals("1.0.0", release?.version)
        assertEquals("https://github.com/ego1s1/mori/releases/tag/v1.0.0", release?.htmlUrl)
        assertNull(release?.apkUrl)
    }

    @Test
    fun parseRejectsMissingOrGarbageTag() {
        assertNull(UpdateChecker.parseLatestRelease("""{"name":"x"}"""))
        assertNull(UpdateChecker.parseLatestRelease("""{"tag_name":"main"}"""))
        assertNull(UpdateChecker.parseLatestRelease("""{"tag_name":"v"}"""))
    }

    @Test
    fun newerReleaseIsAvailable() {
        assertTrue(UpdateChecker.isNewer("0.7.0", "0.6.0"))
        assertTrue(UpdateChecker.isNewer("1.0.0", "0.9.9"))
        assertTrue(UpdateChecker.isNewer("0.6.1", "0.6.0"))
    }

    @Test
    fun sameOrOlderIsNotNewer() {
        assertFalse(UpdateChecker.isNewer("0.6.0", "0.6.0"))
        assertFalse(UpdateChecker.isNewer("0.5.0", "0.6.0"))
        assertFalse(UpdateChecker.isNewer("0.6", "0.6.0"))
    }

    @Test
    fun devVersionSchemeComparesByNumbers() {
        // Dev builds are 0.1.<commit-count>; a stable release must still win
        // when its numbers are higher, and lose when they are not.
        assertTrue(UpdateChecker.isNewer("0.7.0", "0.1.812"))
        assertFalse(UpdateChecker.isNewer("0.1.500", "0.1.812"))
        assertTrue(UpdateChecker.isNewer("0.1.900", "0.1.812"))
    }

    @Test
    fun unparseableVersionsAreNeverNewer() {
        assertFalse(UpdateChecker.isNewer("main", "0.6.0"))
        assertFalse(UpdateChecker.isNewer("0.7.0", "main"))
        assertFalse(UpdateChecker.isNewer("", ""))
        assertFalse(UpdateChecker.isParseableVersion("1"))
        assertTrue(UpdateChecker.isParseableVersion("1.0"))
    }

    @Test
    fun suffixesAreIgnoredForComparison() {
        // Stable-only releases: a suffixed dev build compares equal to its
        // stable core, in both directions.
        assertFalse(UpdateChecker.isNewer("0.7.0", "0.7.0-beta.1"))
        assertFalse(UpdateChecker.isNewer("0.7.0-beta.1", "0.7.0"))
    }
}
