package io.github.trysac.contract_testing_pact

internal class ParsedPact(
    val path: String,
    val root: Json,
)

/** Runs every rule over the collected files and returns findings in a stable order. */
internal object Analyzer {
    private const val PACT_SUFFIX = ".pact.json"

    fun analyze(files: List<InputFile>): List<Finding> {
        val pacts = files.filter { it.path.endsWith(PACT_SUFFIX) }.map { ParsedPact(it.path, parse(it)) }
        val sources = files.filter { !it.path.endsWith(PACT_SUFFIX) }
        val corpus = Corpus.build(sources)
        val out = mutableListOf<Finding>()
        pacts.forEach { out += PactRules.check(it.path, it.root, corpus) }
        sources.forEach { out += SourceRules.check(it) }
        out += ProviderRules.check(pacts, sources)
        return out.distinct().sortedWith(compareBy<Finding>({ it.file }, { it.line }, { it.rule }, { it.message }))
    }

    private fun parse(file: InputFile): Json =
        try {
            JsonParser.parse(file.text)
        } catch (e: PactReviewException) {
            throw PactReviewException(e.code, "${file.path}: ${e.message}", e)
        }
}
