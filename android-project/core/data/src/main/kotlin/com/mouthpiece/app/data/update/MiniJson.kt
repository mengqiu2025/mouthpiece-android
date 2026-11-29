package com.mouthpiece.app.data.update

/**
 * 极小 JSON 解析器，只覆盖「解析 GitHub Release 响应」所需的结构。
 *
 * 为什么不用 `org.json`：`:core:data` 的单元测试跑在普通 JVM 上，
 * `android.jar` 里的 `org.json` 是 stub（调用即抛 `Stub!`），而本解析器是纯 Kotlin，
 * 可以直接在 JVM 单测里验证（见 `GitHubReleaseParserTest`）。仅内部使用，不对外暴露。
 */
internal sealed interface JsonValue {

    data class Obj(val fields: Map<String, JsonValue>) : JsonValue

    data class Arr(val items: List<JsonValue>) : JsonValue

    data class Str(val value: String) : JsonValue

    data class Num(val raw: String) : JsonValue

    data class Bool(val value: Boolean) : JsonValue

    data object Null : JsonValue
}

internal object MiniJson {

    /** 解析失败（结构不完整 / 非法转义 / 尾部有多余内容）返回 null，不抛异常。 */
    fun parse(text: String): JsonValue? {
        val input = text.removePrefix("\uFEFF")
        val parser = Parser(input)
        return try {
            val value = parser.readValue()
            parser.skipWhitespace()
            if (parser.index == input.length) value else null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private class Parser(private val text: String) {

        var index = 0

        fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) index++
        }

        fun readValue(): JsonValue {
            skipWhitespace()
            require(index < text.length) { "unexpected end of input" }
            return when (text[index]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> JsonValue.Str(readString())
                't' -> {
                    expect("true")
                    JsonValue.Bool(true)
                }

                'f' -> {
                    expect("false")
                    JsonValue.Bool(false)
                }

                'n' -> {
                    expect("null")
                    JsonValue.Null
                }

                else -> readNumber()
            }
        }

        private fun readObject(): JsonValue.Obj {
            expect('{')
            skipWhitespace()
            val fields = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                index++
                return JsonValue.Obj(fields)
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                fields[key] = readValue()
                skipWhitespace()
                when (val next = peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return JsonValue.Obj(fields)
                    }

                    else -> throw IllegalArgumentException("unexpected '$next' in object")
                }
            }
        }

        private fun readArray(): JsonValue.Arr {
            expect('[')
            skipWhitespace()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                index++
                return JsonValue.Arr(items)
            }
            while (true) {
                items.add(readValue())
                skipWhitespace()
                when (val next = peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return JsonValue.Arr(items)
                    }

                    else -> throw IllegalArgumentException("unexpected '$next' in array")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val builder = StringBuilder()
            while (true) {
                require(index < text.length) { "unterminated string" }
                when (val ch = text[index++]) {
                    '"' -> return builder.toString()
                    '\\' -> {
                        require(index < text.length) { "unterminated escape" }
                        when (val escaped = text[index++]) {
                            '"' -> builder.append('"')
                            '\\' -> builder.append('\\')
                            '/' -> builder.append('/')
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                require(index + 4 <= text.length) { "bad unicode escape" }
                                val hex = text.substring(index, index + 4)
                                index += 4
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("bad unicode escape")
                                builder.append(code.toChar())
                            }

                            else -> throw IllegalArgumentException("bad escape '\\$escaped'")
                        }
                    }

                    else -> builder.append(ch)
                }
            }
        }

        private fun readNumber(): JsonValue.Num {
            val start = index
            while (index < text.length && text[index] in NUMBER_CHARS) index++
            require(index > start) { "unexpected character '${text[start]}'" }
            return JsonValue.Num(text.substring(start, index))
        }

        private fun expect(ch: Char) {
            require(index < text.length && text[index] == ch) { "expected '$ch'" }
            index++
        }

        private fun expect(literal: String) {
            require(text.startsWith(literal, index)) { "expected '$literal'" }
            index += literal.length
        }

        private fun peek(): Char {
            require(index < text.length) { "unexpected end of input" }
            return text[index]
        }

        private companion object {
            val NUMBER_CHARS = charArrayOf('-', '+', '.', 'e', 'E', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
        }
    }
}
