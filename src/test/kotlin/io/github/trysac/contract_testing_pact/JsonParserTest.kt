package io.github.trysac.contract_testing_pact

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class JsonParserTest {
    @Test
    fun parsesNestedValuesWithLines() {
        val root = JsonParser.parse("{\n\"a\": [1, true, null, \"x\"],\n\"b\": {}\n}")
        assertTrue(root is JObj)
        assertEquals(1, root.line)
        val a = root.member("a") as JArr
        assertEquals(2, a.line)
        assertEquals(4, a.items.size)
        assertEquals("x", a.items[3].text())
        assertEquals(3, root.member("b")?.line)
        assertNull(root.member("zzz"))
        assertNull(a.items[0].text())
    }

    @Test
    fun decodesEscapes() {
        assertEquals("A", JsonParser.parse("\"\\u0041\"").text())
        assertEquals("a\nb", JsonParser.parse("\"a\\nb\"").text())
        assertEquals("\"\\/\b\u000C\r\t", JsonParser.parse("\"\\\"\\\\\\/\\b\\f\\r\\t\"").text())
    }

    @Test
    fun parsesNumbers() {
        assertTrue(JsonParser.parse("[-1.5e+3, 0, 12]") is JArr)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "{", "{\"a\"}", "{\"a\":}", "[1,]", "[1 2]", "\"abc", "\"\\x\"", "\"\\u12\"",
            "\"\\u12zz\"", "nul", "01", "{} x", "\"a\u0001\"", "{1:2}", "\"\\",
        ],
    )
    fun rejectsInvalidJson(text: String) {
        val error = assertThrows<PactReviewException> { JsonParser.parse(text) }
        assertEquals("INVALID_JSON", error.code)
    }

    @Test
    fun rejectsDeepNesting() {
        val text = "[".repeat(100) + "]".repeat(100)
        assertEquals("TOO_DEEP", assertThrows<PactReviewException> { JsonParser.parse(text) }.code)
    }

    @Test
    fun clipsLongMessages() {
        val error = PactReviewException("X", "a".repeat(500))
        assertEquals(200, error.message?.length)
    }
}
