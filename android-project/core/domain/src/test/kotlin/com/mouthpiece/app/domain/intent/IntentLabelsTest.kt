package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 意图展示名单测：7 类都有中文名、互不重复、闲聊为「闲聊」。 */
class IntentLabelsTest {

    @Test
    fun `每个意图都有非空且唯一的展示名`() {
        val labels = Intent.entries.map { IntentLabels.of(it) }
        assertEquals(Intent.entries.size, labels.size)
        assertTrue(labels.all { it.isNotBlank() })
        assertEquals("意图展示名不能重复", labels.size, labels.toSet().size)
    }

    @Test
    fun `闲聊展示为闲聊`() {
        assertEquals("闲聊", IntentLabels.of(Intent.CHAT))
    }
}
