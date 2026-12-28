package com.taskflow.app.core.backup

/** Raised when backup JSON is malformed or does not match the expected format. */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Minimal, strict RFC 8259 JSON encoder/decoder with no external dependencies.
 *
 * Lives in pure Kotlin so JVM unit tests can exercise backup parsing,
 * round-tripping, and error rejection without Android's stubbed `org.json`.
 */
internal object BackupJson {
    private const val MAX_DEPTH = 64

    fun encode(value: Any?): String {
        val out = StringBuilder()
        writeValue(out, value, indentLevel = 0)
        out.append('\n')
        return out.toString()
    }

    fun decode(text: String): Any? {
        if (text.isBlank()) throw BackupFormatException("Backup file is empty.")
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue(depth = 0)
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw BackupFormatException("Unexpected trailing content at position ${parser.pos}.")
        }
        return value
    }

    private fun writeValue(out: StringBuilder, value: Any?, indentLevel: Int) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(if (value) "true" else "false")
            is Int, is Long -> out.append(value.toString())
            is Double -> {
                if (!value.isFinite()) throw BackupFormatException("Cannot encode non-finite number.")
                out.append(value.toString())
            }
            is String -> writeString(out, value)
            is List<*> -> writeArray(out, value, indentLevel)
            is Map<*, *> -> writeObject(out, value, indentLevel)
            else -> throw BackupFormatException("Unsupported JSON value type: ${value::class.simpleName}")
        }
    }

    private fun writeString(out: StringBuilder, value: String) {
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch.code < 0x20) {
                    out.append("\\u")
                    out.append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
    }

    private fun writeArray(out: StringBuilder, list: List<*>, indentLevel: Int) {
        if (list.isEmpty()) {
            out.append("[]")
            return
        }
        out.append("[\n")
        list.forEachIndexed { index, item ->
            appendIndent(out, indentLevel + 1)
            writeValue(out, item, indentLevel + 1)
            if (index < list.lastIndex) out.append(',')
            out.append('\n')
        }
        appendIndent(out, indentLevel)
        out.append(']')
    }

    private fun writeObject(out: StringBuilder, map: Map<*, *>, indentLevel: Int) {
        if (map.isEmpty()) {
            out.append("{}")
            return
        }
        out.append("{\n")
        val entries = map.entries.toList()
        entries.forEachIndexed { index, (key, value) ->
            if (key !is String) throw BackupFormatException("JSON object keys must be strings.")
            appendIndent(out, indentLevel + 1)
            writeString(out, key)
            out.append(": ")
            writeValue(out, value, indentLevel + 1)
            if (index < entries.lastIndex) out.append(',')
            out.append('\n')
        }
        appendIndent(out, indentLevel)
        out.append('}')
    }

    private fun appendIndent(out: StringBuilder, level: Int) {
        repeat(level) { out.append("  ") }
    }

    private class Parser(private val src: String) {
        var pos: Int = 0
            private set

        fun isAtEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length) {
                when (src[pos]) {
                    ' ', '\t', '\r', '\n' -> pos++
                    else -> return
                }
            }
        }

        fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) throw BackupFormatException("Backup file is nested too deeply.")
            skipWhitespace()
            if (isAtEnd()) throw BackupFormatException("Unexpected end of JSON input.")
            return when (val ch = src[pos]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw BackupFormatException("Unexpected character '$ch' at position $pos.")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') {
                    throw BackupFormatException("Expected string key at position $pos.")
                }
                val key = parseString()
                if (map.containsKey(key)) {
                    throw BackupFormatException("Duplicate JSON key \"$key\".")
                }
                skipWhitespace()
                expect(':')
                val value = parseValue(depth)
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw BackupFormatException("Expected ',' or '}' at position $pos.")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw BackupFormatException("Expected ',' or ']' at position $pos.")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when {
                    ch == '"' -> return out.toString()
                    ch == '\\' -> {
                        if (isAtEnd()) throw BackupFormatException("Unterminated escape sequence.")
                        val esc = src[pos++]
                        when (esc) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw BackupFormatException("Invalid unicode escape at position $pos.")
                                }
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw BackupFormatException("Invalid unicode escape \"\\u$hex\".")
                                out.append(code.toChar())
                                pos += 4
                            }
                            else -> throw BackupFormatException("Invalid escape character '\\$esc'.")
                        }
                    }
                    ch.code < 0x20 -> {
                        throw BackupFormatException("Unescaped control character in string at position ${pos - 1}.")
                    }
                    else -> out.append(ch)
                }
            }
            throw BackupFormatException("Unterminated string literal.")
        }

        private fun parseLiteral(expected: String, result: Any?): Any? {
            if (!src.startsWith(expected, startIndex = pos)) {
                throw BackupFormatException("Invalid token at position $pos.")
            }
            pos += expected.length
            return result
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            if (isAtEnd()) throw BackupFormatException("Invalid number at position $start.")
            when (val ch = src[pos]) {
                '0' -> pos++
                in '1'..'9' -> while (pos < src.length && src[pos] in '0'..'9') pos++
                else -> throw BackupFormatException("Invalid number at position $start.")
            }
            var isFloating = false
            if (peek() == '.') {
                isFloating = true
                pos++
                if (isAtEnd() || src[pos] !in '0'..'9') {
                    throw BackupFormatException("Invalid fraction in number at position $start.")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloating = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                if (isAtEnd() || src[pos] !in '0'..'9') {
                    throw BackupFormatException("Invalid exponent in number at position $start.")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloating) {
                val parsed = token.toDoubleOrNull()
                    ?: throw BackupFormatException("Invalid number \"$token\".")
                if (!parsed.isFinite()) {
                    throw BackupFormatException("Number out of range: \"$token\".")
                }
                parsed
            } else {
                token.toLongOrNull()
                    ?: throw BackupFormatException("Integer out of range: \"$token\".")
            }
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun expect(expected: Char) {
            if (isAtEnd() || src[pos] != expected) {
                throw BackupFormatException("Expected '$expected' at position $pos.")
            }
            pos++
        }
    }
}
