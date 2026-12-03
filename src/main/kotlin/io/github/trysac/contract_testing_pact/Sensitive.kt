package io.github.trysac.contract_testing_pact

/** Heuristic detectors of real-looking sensitive data (rule SK092-R06). Values are never echoed. */
internal object Sensitive {
    private const val BASE = 10
    private const val MIN_CARD = 15
    private const val MAX_CARD = 16
    private const val MIN_SECRET = 16
    private val EMAIL = Regex("""[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+)""")
    private val JWT = Regex("""eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]*""")
    private val AWS = Regex("""(?<![A-Za-z0-9])AKIA[0-9A-Z]{16}(?![A-Za-z0-9])""")
    private val CARD = Regex("""(?<!\d)(?:\d[ -]?){14,15}\d(?!\d)""")
    private val SSN = Regex("""(?<!\d)\d{3}-\d{2}-\d{4}(?!\d)""")
    private val SECRET_KEY = Regex("""(?i)password|passwd|secret|token|api[-_]?key|authorization""")
    private val RESERVED_ROOTS = listOf("example.com", "example.org", "example.net", "localhost")
    private val RESERVED_SUFFIXES = listOf(".example", ".test", ".invalid", ".localhost")

    /** Returns a label for the first sensitive pattern found in [text], or null. */
    fun detect(text: String): String? =
        when {
            realEmail(text) -> "real-looking e-mail address"
            JWT.containsMatchIn(text) -> "JSON Web Token"
            AWS.containsMatchIn(text) -> "cloud access key id"
            card(text) -> "payment card number"
            SSN.containsMatchIn(text) -> "national id number"
            else -> null
        }

    /** Flags a high-entropy-looking value stored under a secret-like [key]. */
    fun byKey(
        key: String,
        value: String,
    ): String? = if (SECRET_KEY.containsMatchIn(key) && mixed(value)) "secret-like value" else null

    private fun mixed(value: String): Boolean =
        value.length >= MIN_SECRET && value.any { it.isDigit() } && value.any { it.isLetter() }

    private fun realEmail(text: String): Boolean = EMAIL.findAll(text).any { !reserved(it.groupValues[1].lowercase()) }

    private fun reserved(domain: String): Boolean =
        RESERVED_ROOTS.any { domain == it || domain.endsWith(".$it") } ||
            RESERVED_SUFFIXES.any { domain.endsWith(it) }

    private fun card(text: String): Boolean =
        CARD.findAll(text).any { match ->
            val digits = match.value.filter { it.isDigit() }
            digits.length in MIN_CARD..MAX_CARD && digits[0] in '3'..'6' && luhn(digits)
        }

    private fun luhn(digits: String): Boolean {
        var sum = 0
        digits.reversed().forEachIndexed { index, c ->
            var n = c - '0'
            if (index % 2 == 1) {
                n *= 2
                if (n >= BASE) n -= BASE - 1
            }
            sum += n
        }
        return sum % BASE == 0
    }
}
