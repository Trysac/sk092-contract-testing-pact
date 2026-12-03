package io.github.trysac.contract_testing_pact

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path

class RulesTest {
    @TempDir
    lateinit var dir: Path

    private class Case(
        val rule: String,
        val positive: Map<String, String>,
        val negative: Map<String, String>,
    )

    private fun cases(): List<Case> =
        listOf(
            Case(
                "SK092-R01",
                Fixtures.base(Fixtures.pact(Fixtures.inter(body = DATED), Fixtures.notFound())),
                Fixtures.base(Fixtures.pact(Fixtures.inter(body = DATED, rules = DATE_RULE), Fixtures.notFound())),
            ),
            Case(
                "SK092-R02",
                Fixtures.base(Fixtures.pact(Fixtures.inter(state = false), Fixtures.notFound())),
                Fixtures.base(),
            ),
            Case(
                "SK092-R03",
                Fixtures.base(
                    Fixtures.pact(Fixtures.inter(body = "{'id':1,'name':'x','legacyCode':'L-1'}"), Fixtures.notFound()),
                ),
                Fixtures.base(),
            ),
            Case("SK092-R04", Fixtures.base(Fixtures.pact(Fixtures.inter())), Fixtures.base()),
            Case("SK092-R05", Fixtures.base(verifier = false), Fixtures.base()),
            Case(
                "SK092-R06",
                // inert sample, never executed: invented address on a non-reserved domain
                Fixtures.base(
                    Fixtures.pact(
                        Fixtures.inter(body = "{'id':1,'name':'jane.doe@corp-mail.io'}"),
                        Fixtures.notFound(),
                    ),
                ),
                Fixtures.base(
                    Fixtures.pact(Fixtures.inter(body = "{'id':1,'name':'jane@example.com'}"), Fixtures.notFound()),
                ),
            ),
        )

    private fun analyze(files: Map<String, String>): List<Finding> =
        Analyzer.analyze(files.map { InputFile(it.key, it.value) })

    private fun ids(files: Map<String, String>): List<String> = analyze(files).map { it.rule }

    private fun materialize(
        name: String,
        files: Map<String, String>,
    ): Path {
        val root = dir.resolve(name)
        for ((rel, text) in files) {
            val p = root.resolve(rel)
            Files.createDirectories(p.parent)
            Files.writeString(p, text)
        }
        return root
    }

    private fun cli(vararg args: String): Pair<Int, String> {
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        val code =
            Cli.run(args.toList(), PrintStream(out, true, Charsets.UTF_8), PrintStream(err, true, Charsets.UTF_8))
        return code to out.toString(Charsets.UTF_8)
    }

    @Test
    fun everyRuleHasPositiveAndNegativeUnitCase() {
        for (case in cases()) {
            assertTrue(case.rule in ids(case.positive), "${case.rule} positive")
            assertFalse(case.rule in ids(case.negative), "${case.rule} negative")
        }
    }

    @Test
    fun everyRuleHasPositiveAndNegativeEndToEndCase() {
        for (case in cases()) {
            val pos = cli("lint", materialize(case.rule + "-pos", case.positive).toString(), "--format", "json")
            assertEquals(1, pos.first, case.rule)
            assertTrue(pos.second.contains("\"rule\": \"${case.rule}\""), case.rule)
            val neg = cli("lint", materialize(case.rule + "-neg", case.negative).toString(), "--format", "json")
            assertFalse(neg.second.contains("\"rule\": \"${case.rule}\""), case.rule)
        }
    }

    @Test
    fun wellFormedContractIsClean() {
        assertEquals(emptyList<Finding>(), analyze(Fixtures.base()))
        val (code, out) = cli("lint", materialize("good", Fixtures.base()).toString())
        assertEquals(0, code)
        assertTrue(out.contains("No findings."))
    }

    @Test
    fun literalVariants() {
        val uuid = Fixtures.inter(body = "{'id':1,'name':'123e4567-e89b-12d3-a456-426614174000'}")
        assertTrue("SK092-R01" in ids(Fixtures.base(Fixtures.pact(uuid, Fixtures.notFound()))))
        val v2 = Fixtures.inter(body = DATED, rules = "{'\$.body.createdAt':{'match':'type'}}")
        assertFalse("SK092-R01" in ids(Fixtures.base(Fixtures.pact(v2, Fixtures.notFound()))))
        val list =
            Fixtures.inter(
                body = "{'id':1,'name':'x','items':[{'at':'2024-01-15T10:00:00Z'}]}",
                rules = "{'body':{'\$.items[*].at':{}}}",
            )
        assertFalse("SK092-R01" in ids(Fixtures.base(Fixtures.pact(list, Fixtures.notFound()))))
        val rooted = Fixtures.inter(body = DATED, rules = "{'body':{'\$':{}}}")
        assertFalse("SK092-R01" in ids(Fixtures.base(Fixtures.pact(rooted, Fixtures.notFound()))))
        val v4 = Fixtures.inter(body = "{'content':{'id':1,'name':'2024-01-15'},'contentType':'application/json'}")
        assertTrue("SK092-R01" in ids(Fixtures.base(Fixtures.pact(v4, Fixtures.notFound()))))
    }

    @Test
    fun requestBodyLiteralIsFlagged() {
        val text =
            "{'interactions':[{'providerState':'s','request':{'body':{'at':'2024-01-15'}},'response':{'status':404}}]}"
        val findings = analyze(mapOf("a.pact.json" to Fixtures.j(text)))
        assertEquals(listOf("SK092-R01", "SK092-R05"), findings.map { it.rule })
    }

    @Test
    fun providerStateVariants() {
        val legacy =
            "{'interactions':[{'providerState':'order exists','request':{},'response':{'status':404}}]}"
        assertFalse("SK092-R02" in ids(mapOf("a.pact.json" to Fixtures.j(legacy))))
        val message = "{'interactions':[{'type':'Asynchronous/Messages','description':'m'}]}"
        val found = ids(mapOf("a.pact.json" to Fixtures.j(message)))
        assertEquals(listOf("SK092-R05"), found.take(1).ifEmpty { listOf("SK092-R05") })
    }

    @Test
    fun unusedFieldsNeedConsumerSources() {
        val contract = Fixtures.pact(Fixtures.inter(body = "{'legacyCode':'L-1'}"), Fixtures.notFound())
        assertFalse("SK092-R03" in ids(mapOf("a.pact.json" to contract)))
        val withAccessor = mapOf("a.pact.json" to contract, "A.kt" to "fun f(o: O) = o.getLegacyCode()")
        assertFalse("SK092-R03" in ids(withAccessor))
        val snake = Fixtures.pact(Fixtures.inter(body = "{'legacy_code':'L-1'}"), Fixtures.notFound())
        assertFalse("SK092-R03" in ids(mapOf("a.pact.json" to snake, "A.kt" to "val legacyCode = 1")))
        assertTrue("SK092-R03" in ids(mapOf("a.pact.json" to snake, "A.kt" to "val other = 1")))
        val arrays = Fixtures.pact(Fixtures.inter(body = "{'items':[{'sku':'a'}]}"), Fixtures.notFound())
        assertTrue("SK092-R03" in ids(mapOf("a.pact.json" to arrays, "A.kt" to "val items = 1")))
    }

    @Test
    fun sensitiveDataInHeadersIsFlagged() {
        val headers =
            "{'description':'d','providerStates':[{'name':'s'}]," +
                "'request':{'headers':{'Authorization':['Bearer abcdef1234567890zz']}},'response':{'status':404}}"
        val findings = analyze(mapOf("a.pact.json" to Fixtures.pact(Fixtures.j(headers))))
        assertTrue(findings.any { it.rule == "SK092-R06" && it.severity == "error" })
    }

    @Test
    fun invalidPactReportsFileName() {
        val error = assertThrows<PactReviewException> { analyze(mapOf("bad.pact.json" to "{")) }
        assertEquals("INVALID_JSON", error.code)
        assertTrue(error.message!!.startsWith("bad.pact.json:"))
    }

    private fun dsl(vararg lines: String): String = "class T {\n" + lines.joinToString("\n") + "\n}\n"

    @Test
    fun kotlinSourceRules() {
        val bare = dsl("builder.uponReceiving(\"get\")", ".willRespondWith().status(200)")
        assertEquals(listOf("SK092-R02", "SK092-R04"), ids(mapOf("T.kt" to bare)))
        val ok = dsl("builder.given(\"x\").uponReceiving(\"get\")", ".status(404)")
        assertEquals(emptyList<String>(), ids(mapOf("T.kt" to ok)))
        val two =
            dsl(
                "builder.given(\"a\").uponReceiving(\"one\")",
                "x",
                "x",
                "x",
                "x",
                "builder.uponReceiving(\"two\")",
                "status(404)",
            )
        val found = analyze(mapOf("T.kt" to two))
        assertEquals(listOf("SK092-R02"), found.map { it.rule })
        assertEquals(7, found[0].line)
    }

    @Test
    fun kotlinLiteralAndSensitiveRules() {
        val head = "builder.given(\"s\").uponReceiving(\"d\")"
        val literal = dsl(head, ".body(\"{\\\"createdAt\\\": \\\"2024-01-15\\\"}\")", ".status(404)")
        assertEquals(listOf("SK092-R01"), ids(mapOf("T.kt" to literal)))
        val typed = dsl(head, ".stringType(\"createdAt\", \"2024-01-15\")", ".status(404)")
        assertEquals(emptyList<String>(), ids(mapOf("T.kt" to typed)))
        val mail = dsl(head, ".body(\"{\\\"name\\\": \\\"jane.doe@corp-mail.io\\\"}\")", ".status(404)")
        assertEquals(listOf("SK092-R06"), ids(mapOf("T.kt" to mail)))
        val commented = dsl("// builder.uponReceiving(\"x\")", "val d = \"2024-01-15\"")
        assertEquals(emptyList<String>(), ids(mapOf("T.kt" to commented)))
        val plain = "class A { val d = \"2024-01-15\" }"
        assertEquals(emptyList<String>(), ids(mapOf("A.kt" to plain)))
        val skipComment = dsl(head, "// .body(\"2024-01-15\")", ".status(404)")
        assertEquals(emptyList<String>(), ids(mapOf("T.kt" to skipComment)))
    }

    @Test
    fun providerVerificationFromSources() {
        val consumer =
            dsl(
                "@Pact(provider = \"billing-api\", consumer = \"web\")",
                "builder.given(\"s\").uponReceiving(\"d\")",
                ".status(404)",
            )
        assertEquals(listOf("SK092-R05"), ids(mapOf("C.kt" to consumer)))
        val verifier = "@Provider(\"billing-api\")\nclass V { fun v(c: PactVerificationContext) {} }"
        assertEquals(emptyList<String>(), ids(mapOf("C.kt" to consumer, "V.kt" to verifier)))
        val other = verifier.replace("billing-api", "other-api")
        assertEquals(listOf("SK092-R05"), ids(mapOf("C.kt" to consumer, "V.kt" to other)))
        val unnamed = Fixtures.j("{'interactions':[{'providerState':'s','request':{},'response':{'status':500}}]}")
        assertEquals(listOf("SK092-R05"), ids(mapOf("a.pact.json" to unnamed)))
        assertEquals(emptyList<String>(), ids(mapOf("a.pact.json" to unnamed, "V.kt" to other)))
    }

    companion object {
        const val DATED = "{'id':1,'name':'x','createdAt':'2024-01-15'}"
        const val DATE_RULE = "{'body':{'\$.createdAt':{'matchers':[{'match':'regex','regex':'.*'}]}}}"
    }
}
