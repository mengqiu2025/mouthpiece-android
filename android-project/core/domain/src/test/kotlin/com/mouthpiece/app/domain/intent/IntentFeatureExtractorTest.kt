package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 特征抽取单测：归一化/截断/哈希的确定性。
 *
 * 与训练脚本的**逐位一致性**由 [ModelIntentClassifierTest] 用模型自带的 golden 数据校验，
 * 这里覆盖归一化与边界行为。
 */
class IntentFeatureExtractorTest {

    @Test
    fun `全角转半角且大写转小写`() {
        assertEquals("abc123", IntentFeatureExtractor.normalize("ＡＢＣ１２３"))
    }

    @Test
    fun `全角空格与连续空白折叠`() {
        assertEquals("你 好 呀", IntentFeatureExtractor.normalize("  你\u3000\u3000好\t\t呀  "))
    }

    @Test
    fun `空文本归一化为空`() {
        assertEquals("", IntentFeatureExtractor.normalize(""))
        assertEquals("", IntentFeatureExtractor.normalize("   \t \u3000 "))
        assertEquals(0, IntentFeatureExtractor.buckets("", 4096).size)
    }

    @Test
    fun `超长输入截断到 512 个 UTF-16 code unit`() {
        val long = "啊".repeat(2000)
        assertEquals(IntentFeatureExtractor.MAX_UTF16_UNITS, IntentFeatureExtractor.normalize(long).length)
    }

    @Test
    fun `截断不会留下半个代理对`() {
        // 512 个 BMP 字符后再放一个非 BMP 字符（占 2 个 code unit），截断点会落在代理对中间
        val text = "a".repeat(511) + "😀" + "tail"
        val normalized = IntentFeatureExtractor.normalize(text)
        // 截断后若尾部是孤立高代理，会再丢一个 code unit → 511 或 512
        assertTrue(
            "截断长度异常：${normalized.length}",
            normalized.length == IntentFeatureExtractor.MAX_UTF16_UNITS ||
                normalized.length == IntentFeatureExtractor.MAX_UTF16_UNITS - 1,
        )
        assertTrue("结尾不应是孤立的高代理", !normalized.last().isHighSurrogate())
        assertTrue("结尾不应该是索引越界", normalized.isNotEmpty())
    }

    @Test
    fun `桶号升序去重且确定性`() {
        val a = IntentFeatureExtractor.buckets("周末一起吃饭吗", 4096)
        val b = IntentFeatureExtractor.buckets("周末一起吃饭吗", 4096)
        assertArrayEquals(a, b)
        val distinct = a.toSet()
        assertEquals(distinct.size, a.size)
        for (i in 1 until a.size) {
            assertTrue("桶号必须升序", a[i] > a[i - 1])
        }
        for (bucket in a) {
            assertTrue("桶号必须在 [0, buckets) 内", bucket in 0 until 4096)
        }
    }

    @Test
    fun `桶数与归一化不影响非 ASCII 内容`() {
        val buckets = IntentFeatureExtractor.buckets("对不起我错了", 2048)
        assertTrue(buckets.isNotEmpty())
        // 归一化不应吃掉中文
        assertEquals("对不起我错了", IntentFeatureExtractor.normalize("对不起我错了"))
    }
}
