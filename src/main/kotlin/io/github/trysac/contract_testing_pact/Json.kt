package io.github.trysac.contract_testing_pact

private const val HEX_DIGITS = 4
private const val HEX_RADIX = 16
private const val MAX_DEPTH = 64
private val NUMBER = Regex("""-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?""")

/** A parsed JSON value with the 1-based line where it starts. */
internal sealed interface Json {
    val line: Int
}

/** A JSON object; members keep their source order. */
internal class JObj(
    override val line: Int,
    val members: Map<String, Json>,
) : Json

/** A JSON array. */
internal class JArr(
    override val line: Int,
    val items: List<Json>,
) : Json

/** A JSON string, decoded. */
internal class JStr(
    override val line: Int,
    val value: String,
) : Json

/** A JSON number, `true`, `false` or `null`, as its raw token. */
internal class JLit(
    override val line: Int,
    val text: String,
) : Json

/** The member [key] when this is an object that has it. */
internal fun Json?.member(key: String): Json? = (this as? JObj)?.members?.get(key)

/** The decoded text when this is a JSON string. */
internal fun Json?.text(): String? = (this as? JStr)?.value

/** A position in the JSON text. */
internal class Cursor(
    val text: String,
) {
    var pos = 0
    var line = 1

    fun fail(what: String): Nothing = throw PactReviewException("INVALID_JSON", "$what at line $line")

    fun peek(): Char = if (pos < text.length) text[pos] else fail("unexpected end of input")

    fun skip() {
        while (pos < text.length && text[pos].isWhitespace()) {
            if (text[pos] == '\n') line++
            pos++
        }
    }
}

private fun Cursor.str(): String {
    pos++
    val out = StringBuilder()
    while (peek() != '"') {
        val c = text[pos++]
        if (c < ' ') fail("control character in string")
        out.append(if (c == '\\') escape() else c)
    }
    pos++
    return out.toString()
}

private fun Cursor.escape(): Char {
    val c = peek()
    pos++
    return when (c) {
        'n' -> '\n'
        't' -> '\t'
        'r' -> '\r'
        'b' -> '\b'
        'f' -> '\u000C'
        'u' -> unicode()
        '"', '\\', '/' -> c
        else -> fail("bad escape")
    }
}

private fun Cursor.unicode(): Char {
    val end = pos + HEX_DIGITS
    if (end > text.length) fail("bad unicode escape")
    val digits = text.substring(pos, end)
    if (!digits.all { it.digitToIntOrNull(HEX_RADIX) != null }) fail("bad unicode escape")
    pos = end
    return digits.toInt(HEX_RADIX).toChar()
}

private fun Cursor.number(): String {
    val token = NUMBER.matchAt(text, pos)?.value ?: fail("bad number")
    pos += token.length
    return token
}

private fun Cursor.word(word: String): String {
    if (!text.startsWith(word, pos)) fail("bad literal")
    pos += word.length
    return word
}

/** Strict JSON reader that keeps the line of every value. */
internal object JsonParser {
    /** Parses [text]; throws [PactReviewException] (`INVALID_JSON`, `TOO_DEEP`) when it is not valid. */
    fun parse(text: String): Json = Reader(text).document()
}

private class Reader(
    text: String,
) {
    private val cur = Cursor(text)
    private var depth = 0

    fun document(): Json {
        val value = value()
        cur.skip()
        if (cur.pos != cur.text.length) cur.fail("trailing data")
        return value
    }

    private fun value(): Json {
        cur.skip()
        val line = cur.line
        return when (val c = cur.peek()) {
            '{' -> nested { obj(line) }
            '[' -> nested { arr(line) }
            '"' -> JStr(line, cur.str())
            't' -> JLit(line, cur.word("true"))
            'f' -> JLit(line, cur.word("false"))
            'n' -> JLit(line, cur.word("null"))
            else -> if (c == '-' || c in '0'..'9') JLit(line, cur.number()) else cur.fail("unexpected character")
        }
    }

    private fun <T> nested(block: () -> T): T {
        depth++
        if (depth > MAX_DEPTH) throw PactReviewException("TOO_DEEP", "nesting deeper than $MAX_DEPTH levels")
        val result = block()
        depth--
        return result
    }

    private fun obj(line: Int): JObj {
        cur.pos++
        val members = LinkedHashMap<String, Json>()
        cur.skip()
        if (cur.peek() == '}') {
            cur.pos++
        } else {
            do {
                cur.skip()
                if (cur.peek() != '"') cur.fail("expected a key")
                val key = cur.str()
                cur.skip()
                if (cur.peek() != ':') cur.fail("expected ':'")
                cur.pos++
                members[key] = value()
                cur.skip()
            } while (more('}'))
        }
        return JObj(line, members)
    }

    private fun arr(line: Int): JArr {
        cur.pos++
        val items = ArrayList<Json>()
        cur.skip()
        if (cur.peek() == ']') {
            cur.pos++
        } else {
            do {
                items.add(value())
                cur.skip()
            } while (more(']'))
        }
        return JArr(line, items)
    }

    private fun more(close: Char): Boolean {
        val c = cur.peek()
        cur.pos++
        if (c != ',' && c != close) cur.fail("expected ',' or '$close'")
        return c == ','
    }
}
