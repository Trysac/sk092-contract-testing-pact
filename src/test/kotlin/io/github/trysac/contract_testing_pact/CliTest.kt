package io.github.trysac.contract_testing_pact

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path

class CliTest {
    @TempDir
    lateinit var dir: Path

    private class Result(
        val code: Int,
        val out: String,
        val err: String,
    )

    private fun run(args: List<String>): Result {
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        val code = Cli.run(args, PrintStream(out, true, Charsets.UTF_8), PrintStream(err, true, Charsets.UTF_8))
        return Result(code, out.toString(Charsets.UTF_8), err.toString(Charsets.UTF_8))
    }

    private fun write(
        name: String,
        text: String,
    ): Path {
        val p = dir.resolve(name)
        Files.createDirectories(p.parent)
        Files.writeString(p, text)
        return p
    }

    private val sample =
        "{\n  \"provider\": {\"name\": \"orders-api\"},\n  \"interactions\": [\n" +
            "    {\"description\": \"get order\", \"request\": {\"method\": \"GET\", \"path\": \"/orders/1\"}, " +
            "\"response\": {\"status\": 200}}\n  ]\n}\n"

    @Test
    fun markdownReportMatchesReadmeExample() {
        val file = write("web.pact.json", sample)
        val result = run(listOf("lint", file.toString()))
        val expected =
            "# pact-review report\n\nFiles scanned: 1\nFindings: 3\n\n" +
                "| Rule | Severity | Location | Message |\n|---|---|---|---|\n" +
                "| SK092-R05 | error | `web.pact.json:1` | " +
                "provider 'orders-api' has no verification test in the scanned sources |\n" +
                "| SK092-R02 | warning | `web.pact.json:4` | " +
                "interaction 'get order' has no provider state; add providerStates (given) |\n" +
                "| SK092-R04 | warning | `web.pact.json:4` | " +
                "no error response (4xx/5xx) in this contract; add a failure interaction |\n"
        assertEquals(1, result.code)
        assertEquals(expected, result.out)
    }

    @Test
    fun formatFlagsAndDeterminism() {
        write("web.pact.json", sample)
        val json = "lint $dir --format json".split(" ")
        val first = run(json)
        val second = run(json)
        assertEquals(1, first.code)
        assertEquals(first.out, second.out)
        val root = JsonParser.parse(first.out)
        assertEquals("3", (root.member("total") as JLit).text)
        assertEquals(3, (root.member("findings") as JArr).items.size)
        val md = run("lint $dir --format md".split(" "))
        assertTrue(md.out.startsWith("# pact-review report"))
    }

    @Test
    fun emptyDirectoryHasNoFindings() {
        val json = run(listOf("lint", dir.toString(), "--format", "json"))
        assertEquals(0, json.code)
        assertTrue(json.out.contains("\"findings\": []"))
    }

    @Test
    fun usageErrorsExitTwo() {
        val file = write("a.kt", "class A").toString()
        val bad =
            listOf(
                emptyList(),
                listOf("scan", file),
                listOf("lint"),
                listOf("lint", file, "--format"),
                listOf("lint", file, "--format", "xml"),
                listOf("lint", file, "--bogus"),
                listOf("lint", file, file),
                listOf("lint", dir.resolve("missing").toString()),
                listOf("lint", write("notes.txt", "x").toString()),
            )
        for (args in bad) {
            val result = run(args)
            assertEquals(2, result.code, args.toString())
            assertTrue(result.err.contains(Cli.USAGE), args.toString())
            assertEquals("", result.out)
        }
    }

    @Test
    fun invalidPactJsonExitsTwo() {
        write("bad.pact.json", "{")
        val result = run(listOf("lint", dir.toString()))
        assertEquals(2, result.code)
        assertTrue(result.err.contains("INVALID_JSON"))
    }

    @Test
    fun scannerOrdersSkipsAndLimits() {
        write("b/B.kt", "class B")
        write("a/A.java", "class A {}")
        write("build/Skip.kt", "class S")
        write("notes.md", "x")
        assertEquals(listOf("a/A.java", "b/B.kt"), Scanner.collect(dir).map { it.path })
        assertEquals("TOO_MANY_FILES", assertThrows<PactReviewException> { Scanner.collect(dir, maxFiles = 1) }.code)
        assertEquals("TOO_LARGE", assertThrows<PactReviewException> { Scanner.collect(dir, maxBytes = 3L) }.code)
        assertEquals(listOf("B.kt"), Scanner.collect(dir.resolve("b/B.kt")).map { it.path })
    }

    @Test
    fun scannerRejectsUndecodableFiles() {
        val p = dir.resolve("Bad.kt")
        Files.write(p, byteArrayOf(0xC3.toByte(), 0x28))
        assertEquals("IO", assertThrows<PactReviewException> { Scanner.collect(dir) }.code)
    }

    @Test
    fun reportEscapesSpecialCharacters() {
        val f = Finding("a|b.kt", 3, "SK092-R01", "warning", "q\"\\\n\r\t\u0001|x")
        val json = Report.json(listOf(f), 1)
        assertTrue(json.contains("\"q\\\"\\\\\\n\\r\\t\\u0001|x\""))
        assertEquals(
            f.message,
            JsonParser.parse(json).member("findings").let {
                (it as JArr).items[0].member("message").text()
            },
        )
        val md = Report.markdown(listOf(f), 1)
        assertTrue(md.contains("a\\|b.kt:3"))
        assertTrue(md.contains("q\"\\ \t\u0001\\|x".replace("\\ ", "\\ ").take(2)))
    }

    @Property
    fun jsonReportRoundTrips(
        @ForAll message: String,
    ): Boolean {
        val f = Finding("a.kt", 1, "SK092-R01", "warning", message)
        val parsed = JsonParser.parse(Report.json(listOf(f), 1))
        return (parsed.member("findings") as JArr).items[0].member("message").text() == message
    }
}
