package io.github.trysac.contract_testing_pact

/** Identifiers used by consumer code, outside contract-definition lines (rule SK092-R03). */
internal class Corpus private constructor(
    private val tokens: Set<String>,
) {
    /** True when some consumer code was found, so unused fields can be judged. */
    val hasSources: Boolean = tokens.isNotEmpty()

    fun uses(key: String): Boolean = normalize(key) in tokens

    companion object {
        private val DSL =
            listOf(
                "stringType",
                "stringValue",
                "PactDslJsonBody",
                "uponReceiving",
                "willRespondWith",
                "numberType",
                "integerType",
                "datetime",
                "stringMatcher",
                ".body(",
            )
        private val TOKEN = Regex("[A-Za-z0-9_]+")
        private val ACCESSOR = Regex("(?:get|set|is)([A-Z][A-Za-z0-9_]*)")

        fun build(sources: List<InputFile>): Corpus {
            val tokens = HashSet<String>()
            for (file in sources) {
                for (line in file.text.lines()) {
                    if (DSL.none { it in line } && !line.trimStart().startsWith("//")) addTokens(line, tokens)
                }
            }
            return Corpus(tokens)
        }

        private fun addTokens(
            line: String,
            tokens: MutableSet<String>,
        ) {
            for (m in TOKEN.findAll(line)) {
                tokens.add(normalize(m.value))
                ACCESSOR.matchEntire(m.value)?.let { tokens.add(normalize(it.groupValues[1])) }
            }
        }

        fun normalize(text: String): String = text.filter { it.isLetterOrDigit() }.lowercase()
    }
}
