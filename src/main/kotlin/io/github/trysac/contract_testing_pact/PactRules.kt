package io.github.trysac.contract_testing_pact

/** Rules over parsed pact JSON files (v2, v3 and v4 layouts). */
internal object PactRules {
    private const val MAX_SHOWN = 40
    private const val MIN_ERROR = 400
    private const val MAX_ERROR = 599

    fun check(
        path: String,
        root: Json,
        corpus: Corpus,
    ): List<Finding> {
        val interactions = httpInteractions(root)
        val out = mutableListOf<Finding>()
        for (i in interactions) {
            out += missingState(path, i)
            out += literals(path, i)
            out += unusedFields(path, i, corpus)
            out += sensitive(path, i)
        }
        out += missingErrorCase(path, interactions)
        return out
    }

    private fun httpInteractions(root: Json): List<Json> =
        (root.member("interactions") as? JArr)?.items.orEmpty().filter {
            it is JObj && (it.members.containsKey("request") || it.members.containsKey("response"))
        }

    private fun describe(interaction: Json): String =
        "interaction '${interaction.member("description").text()?.take(MAX_SHOWN) ?: "unnamed"}'"

    private fun missingState(
        path: String,
        interaction: Json,
    ): List<Finding> {
        val states = interaction.member("providerStates")
        val legacy = interaction.member("providerState").text()
        val has = (states is JArr && states.items.isNotEmpty()) || !legacy.isNullOrBlank()
        return if (has) {
            emptyList()
        } else {
            listOf(
                finding(
                    path,
                    interaction.line,
                    Rule.R02,
                    "${describe(interaction)} has no provider state; add providerStates (given)",
                ),
            )
        }
    }

    private fun missingErrorCase(
        path: String,
        interactions: List<Json>,
    ): List<Finding> =
        if (interactions.isEmpty() || interactions.any { isError(it) }) {
            emptyList()
        } else {
            listOf(
                finding(
                    path,
                    interactions[0].line,
                    Rule.R04,
                    "no error response (4xx/5xx) in this contract; add a failure interaction",
                ),
            )
        }

    private fun isError(interaction: Json): Boolean {
        val status = (interaction.member("response").member("status") as? JLit)?.text?.toIntOrNull() ?: 0
        return status in MIN_ERROR..MAX_ERROR
    }

    private fun literals(
        path: String,
        interaction: Json,
    ): List<Finding> =
        listOf("request", "response").flatMap { part ->
            val section = interaction.member(part)
            val rules = PactWalk.ruleKeys(section)
            val found = mutableListOf<Pair<String, JStr>>()
            bodyOf(section)?.let { PactWalk.leaves(it, "\$", found) }
            found
                .filter { (p, v) -> Patterns.WHOLE.matches(v.value) && !PactWalk.covered(p, rules) }
                .map { (p, v) ->
                    val text = "literal '${v.value.take(MAX_SHOWN)}' in $part body at $p; use a type or regex matcher"
                    finding(path, v.line, Rule.R01, text)
                }
        }

    private fun bodyOf(section: Json?): Json? {
        val body = section.member("body")
        val wrapped =
            body is JObj && body.members.containsKey("content") &&
                (body.members.containsKey("contentType") || body.members.containsKey("encoded"))
        return if (wrapped) body.member("content") else body
    }

    private fun unusedFields(
        path: String,
        interaction: Json,
        corpus: Corpus,
    ): List<Finding> {
        val body = bodyOf(interaction.member("response"))
        if (!corpus.hasSources || body == null) return emptyList()
        val keys = linkedSetOf<String>()
        PactWalk.collectKeys(body, keys)
        return keys.filter { !corpus.uses(it) }.map {
            val text = "response field '${it.take(
                MAX_SHOWN,
            )}' of ${describe(interaction)} is not used by any consumer source"
            finding(path, interaction.line, Rule.R03, text)
        }
    }

    private fun sensitive(
        path: String,
        interaction: Json,
    ): List<Finding> {
        val found = mutableListOf<Pair<String, JStr>>()
        PactWalk.strings(interaction, "", found)
        return found.mapNotNull { (key, v) ->
            val label = Sensitive.detect(v.value) ?: Sensitive.byKey(key, v.value)
            label?.let {
                finding(
                    path,
                    v.line,
                    Rule.R06,
                    "possible $it in '${key.take(MAX_SHOWN)}'; use an invented value",
                )
            }
        }
    }
}
