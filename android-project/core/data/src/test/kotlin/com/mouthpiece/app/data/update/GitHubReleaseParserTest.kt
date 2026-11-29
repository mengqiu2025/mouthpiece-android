package com.mouthpiece.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [GitHubReleaseParser] 的纯 JVM 测试（不依赖 Android / org.json）。 */
class GitHubReleaseParserTest {

    private val fullReleaseJson = """
        {
          "url": "https://api.github.com/repos/mengqiu2025/mouthpiece-android/releases/1",
          "tag_name": "v0.1.7",
          "name": "嘴替 v0.1.7 · 重建版",
          "html_url": "https://github.com/mengqiu2025/mouthpiece-android/releases/tag/v0.1.7",
          "body": "## 嘴替 v0.1.7\n\n- 新增自动检查更新\n- 修复 \"小问题\"\n",
          "prerelease": false,
          "draft": false,
          "assets": [
            {
              "name": "mouthpiece-v0.1.7-debug.apk",
              "size": 10914095,
              "browser_download_url": "https://github.com/mengqiu2025/mouthpiece-android/releases/download/v0.1.7/mouthpiece-v0.1.7-debug.apk"
            },
            {
              "name": "mouthpiece-v0.1.7-release.apk",
              "size": 1409682,
              "browser_download_url": "https://github.com/mengqiu2025/mouthpiece-android/releases/download/v0.1.7/mouthpiece-v0.1.7-release.apk"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesTagAndPrefersReleaseApkAsset() {
        val release = GitHubReleaseParser.parse(fullReleaseJson)!!
        assertEquals("v0.1.7", release.tag)
        assertEquals("0.1.7", release.versionName)
        assertEquals(
            "https://github.com/mengqiu2025/mouthpiece-android/releases/tag/v0.1.7",
            release.releaseUrl,
        )
        assertEquals(
            "https://github.com/mengqiu2025/mouthpiece-android/releases/download/v0.1.7/mouthpiece-v0.1.7-release.apk",
            release.downloadUrl,
        )
        // 说明正文里的转义引号与换行应被正确还原
        assertEquals(true, release.notes.contains("新增自动检查更新"))
        assertEquals(true, release.notes.contains("\"小问题\""))
    }

    @Test
    fun fallsBackToFirstApkWhenNoReleaseAsset() {
        val json = """
            {
              "tag_name": "v0.1.8",
              "html_url": "https://example.com/release",
              "assets": [
                {"name": "app-debug.apk", "browser_download_url": "https://example.com/app-debug.apk"}
              ]
            }
        """.trimIndent()
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("https://example.com/app-debug.apk", release.downloadUrl)
    }

    @Test
    fun keepsNullDownloadUrlWhenNoApkAsset() {
        val json = """
            {"tag_name": "v0.1.9", "html_url": "https://example.com/release", "assets": []}
        """.trimIndent()
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("0.1.9", release.versionName)
        assertNull(release.downloadUrl)
    }

    @Test
    fun rejectsInvalidOrIncompleteJson() {
        assertNull(GitHubReleaseParser.parse(""))
        assertNull(GitHubReleaseParser.parse("not json"))
        assertNull(GitHubReleaseParser.parse("{}"))
        assertNull(GitHubReleaseParser.parse("""{"tag_name": ""}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name": "v0.2.0", """.trimIndent() + "}"))
        assertNull(GitHubReleaseParser.parse("[]"))
    }

    @Test
    fun normalizesTagPrefix() {
        assertEquals("0.1.7", GitHubReleaseParser.normalizeTag("v0.1.7"))
        assertEquals("0.1.7", GitHubReleaseParser.normalizeTag("V0.1.7"))
        assertEquals("0.1.7", GitHubReleaseParser.normalizeTag(" 0.1.7 "))
        assertEquals("release-nightly", GitHubReleaseParser.normalizeTag("release-nightly"))
    }

    @Test
    fun handlesUnicodeEscapesInBody() {
        val json = """{"tag_name":"v0.2.0","html_url":"u","body":"\u65b0\u7248\u672c","assets":[]}"""
        assertEquals("新版本", GitHubReleaseParser.parse(json)!!.notes)
    }
}
