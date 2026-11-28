package com.mouthpiece.app.domain.intent

/**
 * 意图模型的特征抽取（归一化 + 字符 n-gram 哈希）。
 *
 * **必须是纯函数且与训练脚本 `tools/intent/train.py` 逐位一致**：
 * 同一句话在 Python 与 Kotlin 里必须得到完全相同的桶号列表，否则模型精度会崩。
 * 单测用 `IntentModelWeights.GOLDEN_HASH_*` 校验这一点。
 *
 * 特征设计：
 * - 字符 unigram + bigram（中文不需要分词，字 n-gram 已足够表达短句语气）；
 * - 多项式哈希到固定数量的桶（[bucketCount]），内存/包体可控；
 * - 去重（每个桶只计一次）—— 与训练脚本的 `BINARY_FEATURES = True` 对应。
 */
object IntentFeatureExtractor {

    /** 参与分类的最大 UTF-16 code unit 数（超长输入截断，行为与训练脚本一致）。 */
    const val MAX_UTF16_UNITS: Int = 512

    // 哈希参数：与 tools/intent/train.py、export_kotlin.py 完全一致。
    const val UNIGRAM_MULT: Int = 31
    const val UNIGRAM_ADD: Int = 7
    const val BIGRAM_MULT_A: Int = 131
    const val BIGRAM_MULT_B: Int = 1031
    const val BIGRAM_ADD: Int = 0x9E37

    /** 需要折叠为 ASCII 空格的空白字符（与 Python 侧 `WHITESPACE` 集合一致）。 */
    private val WHITESPACE: Set<Char> = setOf(' ', '\t', '\n', '\r', '\u00A0', '\u2007', '\u202F')

    /**
     * 归一化：全角 ASCII → 半角、全角空格 → 空格、ASCII 大写 → 小写、
     * 折叠/裁剪空白、截断到 [MAX_UTF16_UNITS] 个 code unit（不留下半个代理对）。
     */
    fun normalize(text: String): String {
        if (text.isEmpty()) return ""
        val mapped = StringBuilder(text.length)
        for (ch in text) {
            var code = ch.code
            when {
                code in 0xFF01..0xFF5E -> code -= 0xFEE0
                code == 0x3000 -> code = 0x20
            }
            if (code in 0x41..0x5A) code += 0x20
            val c = code.toChar()
            mapped.append(if (c in WHITESPACE) ' ' else c)
        }
        var normalized = mapped.split(' ').filter { it.isNotEmpty() }.joinToString(" ")
        if (normalized.length > MAX_UTF16_UNITS) {
            normalized = normalized.substring(0, MAX_UTF16_UNITS)
            // 截断点落在代理对中间时，丢掉半个字符（与 Python 的 decode(ignore) 行为一致）
            if (normalized.isNotEmpty() && normalized.last().isHighSurrogate()) {
                normalized = normalized.dropLast(1)
            }
        }
        return normalized
    }

    /** 返回升序、去重后的桶号列表（与训练脚本 `features()` 一致）。 */
    fun buckets(text: String, bucketCount: Int): IntArray {
        require(bucketCount > 0) { "bucketCount 必须为正数" }
        val s = normalize(text)
        if (s.isEmpty()) return IntArray(0)
        val seen = HashSet<Int>(s.length * 2)
        for (ch in s) {
            seen.add((ch.code * UNIGRAM_MULT + UNIGRAM_ADD) % bucketCount)
        }
        for (i in 0 until s.length - 1) {
            val h = (s[i].code * BIGRAM_MULT_A + s[i + 1].code * BIGRAM_MULT_B + BIGRAM_ADD) and 0x7FFFFFFF
            seen.add(h % bucketCount)
        }
        val out = seen.toIntArray()
        out.sort()
        return out
    }
}
