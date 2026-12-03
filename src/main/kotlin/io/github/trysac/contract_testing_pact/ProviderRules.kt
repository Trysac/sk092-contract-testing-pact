package io.github.trysac.contract_testing_pact

/** Rule SK092-R05: a provider named by a contract needs a verification test in the scanned sources. */
internal object ProviderRules {
    private val TOKENS =
        listOf(
            "PactVerificationContext",
            "PactVerificationInvocationContextProvider",
            "@PactFolder",
            "@PactBroker",
            "@PactUrl",
            "ProviderVerifier",
            "verifyInteraction",
        )
    private val PACT_PROVIDER = Regex("""@Pact\([^)]*provider\s*=\s*\x22([^\x22]+)\x22""")

    private data class Provider(
        val path: String,
        val line: Int,
        val name: String?,
    )

    fun check(
        pacts: List<ParsedPact>,
        sources: List<InputFile>,
    ): List<Finding> {
        val verifiers = sources.filter { file -> TOKENS.any { it in file.text } }
        val declared =
            pacts.map {
                Provider(
                    it.path,
                    it.root.line,
                    it.root
                        .member("provider")
                        .member("name")
                        .text(),
                )
            } +
                sources.flatMap { declared(it) }
        return declared.filter { !verified(verifiers, it.name) }.map {
            finding(
                it.path,
                it.line,
                Rule.R05,
                "provider '${it.name ?: "unknown"}' has no verification test in the scanned sources",
            )
        }
    }

    private fun verified(
        verifiers: List<InputFile>,
        name: String?,
    ): Boolean = verifiers.any { name == null || "\"$name\"" in it.text }

    private fun declared(file: InputFile): List<Provider> =
        PACT_PROVIDER
            .findAll(file.text)
            .map { m ->
                Provider(file.path, file.text.substring(0, m.range.first).count { it == '\n' } + 1, m.groupValues[1])
            }.distinctBy { it.name }
            .toList()
}
