package com.shixu.pickwords.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateModelsTest {
    @Test
    fun semanticVersionComparesTagsAndDebugSuffixes() {
        assertEquals(SemanticVersion(1, 2, 2), SemanticVersion.parse("v1.2.2"))
        assertEquals(SemanticVersion(1, 2, 2), SemanticVersion.parse("1.2.2-debug"))
        assertTrue(SemanticVersion.parse("1.2.2")!! > SemanticVersion.parse("1.2.1")!!)
        assertTrue(SemanticVersion.parse("2.0.0")!! > SemanticVersion.parse("1.9.9")!!)
        assertNull(SemanticVersion.parse("not-a-version"))
    }

    @Test
    fun releaseParserPrefersArm64Apk() {
        val release = UpdateResponseParser.parse(
            """
            {
              "tag_name": "v1.2.2",
              "name": "拾词 1.2.2",
              "body": "修复音效与释义",
              "published_at": "2026-12-08T12:00:00Z",
              "html_url": "https://github.com/Shixu126/PickWords/releases/tag/v1.2.2",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt", "size": 1},
                {"name": "PickWords-v1.2.2-arm64.apk", "browser_download_url": "https://example.com/app.apk", "size": 100},
                {"name": "app-release.apk", "browser_download_url": "https://example.com/legacy.apk", "size": 100}
              ]
            }
            """.trimIndent()
        )
        assertNotNull(release)
        assertEquals("1.2.2", release!!.versionName)
        assertEquals("https://example.com/app.apk", release.apkUrl)
        assertEquals("PickWords-v1.2.2-arm64.apk", release.apkName)
    }

    @Test
    fun releaseWithoutApkStillHasReleasePage() {
        val release = UpdateResponseParser.parse(
            """
            {
              "tag_name": "v1.2.3",
              "html_url": "https://github.com/Shixu126/PickWords/releases/tag/v1.2.3",
              "assets": []
            }
            """.trimIndent()
        )
        assertNotNull(release)
        assertNull(release!!.apkUrl)
        assertEquals("v1.2.3", release.tagName)
    }
}
