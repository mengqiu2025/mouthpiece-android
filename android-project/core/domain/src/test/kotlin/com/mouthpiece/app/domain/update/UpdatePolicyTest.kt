package com.mouthpiece.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [UpdatePolicy] 的节流与「跳过本版本」规则（纯 JVM）。 */
class UpdatePolicyTest {

    private val hour = 60L * 60 * 1000

    private fun release(tag: String, versionName: String = tag.removePrefix("v")) = ReleaseInfo(
        tag = tag,
        versionName = versionName,
        releaseUrl = "https://github.com/mengqiu2025/mouthpiece-android/releases/tag/$tag",
        downloadUrl = "https://example.com/app.apk",
    )

    @Test
    fun checksWhenNeverCheckedBefore() {
        assertTrue(UpdatePolicy.shouldCheck(nowMillis = 1_000L, lastCheckedAtMillis = 0L))
    }

    @Test
    fun throttlesWithinInterval() {
        val now = 100 * hour
        assertFalse(UpdatePolicy.shouldCheck(now, now - 1 * hour))
        assertFalse(UpdatePolicy.shouldCheck(now, now - 23 * hour))
        assertTrue(UpdatePolicy.shouldCheck(now, now - 24 * hour))
        assertTrue(UpdatePolicy.shouldCheck(now, now - 48 * hour))
    }

    @Test
    fun checksAgainAfterClockRollback() {
        val now = 10 * hour
        assertTrue(UpdatePolicy.shouldCheck(now, now + 5 * hour))
    }

    @Test
    fun promptsOnlyForNewerVersion() {
        val current = "0.1.6"
        assertTrue(UpdatePolicy.shouldPrompt(release("v0.1.7"), current, skippedTag = null))
        assertTrue(UpdatePolicy.shouldPrompt(release("v0.1.10"), current, skippedTag = null))
        assertFalse(UpdatePolicy.shouldPrompt(release("v0.1.6"), current, skippedTag = null))
        assertFalse(UpdatePolicy.shouldPrompt(release("v0.1.5"), current, skippedTag = null))
    }

    @Test
    fun doesNotPromptForSkippedTag() {
        val current = "0.1.6"
        assertFalse(UpdatePolicy.shouldPrompt(release("v0.1.7"), current, skippedTag = "v0.1.7"))
    }

    @Test
    fun promptsAgainForNextVersionAfterSkip() {
        val current = "0.1.6"
        assertTrue(UpdatePolicy.shouldPrompt(release("v0.1.8"), current, skippedTag = "v0.1.7"))
    }

    @Test
    fun neverPromptsWhenVersionsCannotBeCompared() {
        val current = "0.1.6"
        assertFalse(UpdatePolicy.shouldPrompt(release("nightly", versionName = "nightly"), current, null))
        assertFalse(UpdatePolicy.shouldPrompt(release("v0.1.7"), currentVersionName = "", skippedTag = null))
        assertFalse(UpdatePolicy.shouldPrompt(release("", versionName = ""), current, null))
    }

    @Test
    fun displayVersionIsNormalized() {
        assertEquals("0.1.7", UpdatePolicy.displayVersion(release("v0.1.7")))
        assertEquals("nightly", UpdatePolicy.displayVersion(release("nightly", versionName = "")))
    }
}
