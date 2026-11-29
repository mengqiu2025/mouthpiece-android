package com.mouthpiece.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [AppVersion] 的解析与比较规则（纯 JVM）。 */
class AppVersionTest {

    @Test
    fun parsesCommonReleaseTags() {
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("0.1.7"))
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("v0.1.7"))
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("V0.1.7"))
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("  v0.1.7  "))
    }

    @Test
    fun padsMissingSegmentsWithZero() {
        assertEquals(AppVersion(0, 1, 0), AppVersion.parse("0.1"))
        assertEquals(AppVersion(2, 0, 0), AppVersion.parse("2"))
    }

    @Test
    fun ignoresPrereleaseAndBuildSuffix() {
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("0.1.7-rc1"))
        assertEquals(AppVersion(0, 1, 7), AppVersion.parse("v0.1.7+build.3"))
    }

    @Test
    fun rejectsUnparsableInput() {
        assertNull(AppVersion.parse(null))
        assertNull(AppVersion.parse(""))
        assertNull(AppVersion.parse("v"))
        assertNull(AppVersion.parse("abc"))
        assertNull(AppVersion.parse("1.2.3.4"))
        assertNull(AppVersion.parse("1..3"))
        assertNull(AppVersion.parse("1.2.x"))
    }

    @Test
    fun comparesNumericallyNotLexicographically() {
        assertTrue(AppVersion.parse("0.1.10")!! > AppVersion.parse("0.1.9")!!)
        assertTrue(AppVersion.parse("0.2.0")!! > AppVersion.parse("0.1.99")!!)
        assertTrue(AppVersion.parse("1.0.0")!! > AppVersion.parse("0.99.99")!!)
        assertEquals(AppVersion.parse("0.1.7"), AppVersion.parse("v0.1.7"))
    }
}
