package io.github.trysac.contract_testing_pact

internal data class Finding(
    val file: String,
    val line: Int,
    val rule: String,
    val severity: String,
    val message: String,
)

internal object Rule {
    const val R01 = "SK092-R01"
    const val R02 = "SK092-R02"
    const val R03 = "SK092-R03"
    const val R04 = "SK092-R04"
    const val R05 = "SK092-R05"
    const val R06 = "SK092-R06"

    fun severity(rule: String): String = if (rule == R05 || rule == R06) "error" else "warning"
}

internal fun finding(
    file: String,
    line: Int,
    rule: String,
    message: String,
): Finding = Finding(file, line, rule, Rule.severity(rule), message)

internal object Patterns {
    private const val ISO =
        """\d{4}-\d{2}-\d{2}(?:[T ]\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?)?"""
    private const val UUID =
        """[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"""

    /** Matches a whole string that is a literal date, time or UUID. */
    val WHOLE = Regex("(?:$ISO|$UUID)")

    /** Finds a literal date, time or UUID inside a line. */
    val ANY = Regex("$ISO|$UUID")
}
