package com.mouthpiece.app.domain.intent

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 内置模型推理单测。
 *
 * 两个目的：
 * 1. **防漂移**：Kotlin 的特征哈希实现必须与训练脚本（`tools/intent/train.py`）逐位一致，
 *    用导出脚本写入的 golden 数据校验（否则线上精度会和验证集对不上）；
 * 2. **冒烟**：量化权重的推理路径、置信度范围、确定性、空文本兜底。
 */
class ModelIntentClassifierTest {

    private val model = ModelIntentClassifier()

    @Test
    fun `特征哈希与训练脚本一致`() {
        assertTrue("golden 句子不能为空", IntentModelWeights.GOLDEN_HASH_SENTENCES.isNotEmpty())
        assertEquals(
            IntentModelWeights.GOLDEN_HASH_SENTENCES.size,
            IntentModelWeights.GOLDEN_HASH_BUCKETS.size,
        )
        for (i in IntentModelWeights.GOLDEN_HASH_SENTENCES.indices) {
            val text = IntentModelWeights.GOLDEN_HASH_SENTENCES[i]
            val expected = IntentModelWeights.GOLDEN_HASH_BUCKETS[i]
            val actual = IntentFeatureExtractor.buckets(text, IntentModelWeights.BUCKETS)
            assertArrayEquals("哈希与训练脚本不一致：$text", expected, actual)
        }
    }

    @Test
    fun `golden 句子的分类与导出脚本一致`() {
        assertTrue("golden 预测不能为空", IntentModelWeights.GOLDEN_PREDICTIONS.isNotEmpty())
        for ((text, expected) in IntentModelWeights.GOLDEN_PREDICTIONS) {
            assertEquals("句子「$text」的分类与导出脚本不一致", expected, model.classify(text).name)
        }
    }

    @Test
    fun `权重尺寸与结构一致`() {
        assertEquals(
            IntentModelWeights.BUCKETS * IntentModelWeights.CLASS_COUNT,
            IntentModelWeights.WEIGHTS.size,
        )
        assertEquals(Intent.entries.size, IntentModelWeights.CLASS_COUNT)
        assertEquals(Intent.entries.size, IntentModelWeights.BIAS.size)
    }

    @Test
    fun `空文本回退 CHAT`() {
        assertEquals(Intent.CHAT, model.classify(""))
        assertEquals(Intent.CHAT, model.classify("   \u3000 "))
        assertEquals(IntentSource.MODEL, model.predict("").source)
    }

    @Test
    fun `置信度在合法区间且推理确定`() {
        val verdict = model.predict("你怎么又这样")
        assertTrue("置信度应在 (0,1] 内：${verdict.confidence}", verdict.confidence > 0.0 && verdict.confidence <= 1.0000001)
        assertEquals(verdict, model.predict("你怎么又这样"))
        assertEquals(verdict, ModelIntentClassifier().predict("你怎么又这样"))
    }

    @Test
    fun `超长输入不会崩溃`() {
        val long = "这个需求今晚能不能给我".repeat(500)
        val verdict = model.predict(long)
        assertTrue(verdict.intent in Intent.entries)
        assertEquals(IntentSource.MODEL, verdict.source)
    }
}
