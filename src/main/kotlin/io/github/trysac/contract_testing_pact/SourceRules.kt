package io.github.trysac.contract_testing_pact

/** Rules over Kotlin and Java files that define Pact consumer interactions (`uponReceiving(`). */
internal object SourceRules {
    private const val WINDOW = 3
    private val STATUS_ERROR = Regex("""status\w*\s*[(=]\s*[45]\d\d""")
    private val MARKERS = listOf("stringValue(", ".body(", "\\\"")

    // "egex" covers both regex and Regex matcher helpers.
    private val MATCHERS = listOf("stringType", "datetime", "date(", "timestamp", "uuid(", "stringMatcher", "egex")

    fun check(file: InputFile): List<Finding> {
        val lines = file.text.lines()
        val calls = lines.indices.filter { "uponReceiving(" in lines[it] && !comment(lines[it]) }
        return if (calls.isEmpty()) {
            emptyList()
        } else {
            states(file.path, lines, calls) + errorCase(file.path, file.text, calls[0]) + lineRules(file.path, lines)
        }
    }

    private fun comment(line: String): Boolean {
        val t = line.trimStart()
        return t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
    }

    private fun states(
        path: String,
        lines: List<String>,
        calls: List<Int>,
    ): List<Finding> =
        calls.mapIndexedNotNull { k, call ->
            val from = maxOf(call - WINDOW, if (k > 0) calls[k - 1] + 1 else 0)
            val given = (from..call).any { "given(" in lines[it] }
            if (given) {
                null
            } else {
                finding(
                    path,
                    call + 1,
                    Rule.R02,
                    "interaction without provider state; add .given(\"...\") before uponReceiving",
                )
            }
        }

    private fun errorCase(
        path: String,
        text: String,
        first: Int,
    ): List<Finding> =
        if (STATUS_ERROR.containsMatchIn(text)) {
            emptyList()
        } else {
            listOf(
                finding(
                    path,
                    first + 1,
                    Rule.R04,
                    "no error response (4xx/5xx) in this contract; add a failure interaction",
                ),
            )
        }

    private fun lineRules(
        path: String,
        lines: List<String>,
    ): List<Finding> =
        lines.flatMapIndexed { index, line ->
            if (comment(line)) emptyList() else lineFindings(path, index + 1, line)
        }

    private fun lineFindings(
        path: String,
        number: Int,
        line: String,
    ): List<Finding> {
        val out = mutableListOf<Finding>()
        if (MARKERS.any { it in line } && MATCHERS.none { it in line } && Patterns.ANY.containsMatchIn(line)) {
            out += finding(path, number, Rule.R01, "literal date or id in a contract body; use a type or regex matcher")
        }
        Sensitive.detect(line)?.let { out += finding(path, number, Rule.R06, "possible $it in contract source") }
        return out
    }
}
