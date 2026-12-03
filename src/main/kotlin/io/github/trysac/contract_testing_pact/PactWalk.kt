package io.github.trysac.contract_testing_pact

/** Tree walks and matching-rule path helpers shared by the pact rules. */
internal object PactWalk {
    private val INDEX = Regex("""\[(?:\d+|\*)]""")

    fun ruleKeys(section: Json?): Set<String> {
        val rules = section.member("matchingRules") as? JObj ?: return emptySet()
        val nested = (rules.members["body"] as? JObj)?.members?.keys.orEmpty()
        val flat = rules.members.keys.filter { it.startsWith("\$.body") }
        return (nested + flat).map { normalize(it) }.toSet()
    }

    private fun normalize(key: String): String {
        val prefix = "\$.body"
        val bodyKey = key == prefix || key.startsWith("$prefix.") || key.startsWith("$prefix[")
        val base = if (bodyKey) "\$" + key.removePrefix(prefix) else key
        return INDEX.replace(base, "[*]")
    }

    fun covered(
        path: String,
        keys: Set<String>,
    ): Boolean = keys.any { path == it || path.startsWith("$it.") || path.startsWith("$it[") }

    fun leaves(
        value: Json,
        path: String,
        out: MutableList<Pair<String, JStr>>,
    ) {
        when (value) {
            is JObj -> value.members.forEach { (k, c) -> leaves(c, "$path.$k", out) }
            is JArr -> value.items.forEach { leaves(it, "$path[*]", out) }
            is JStr -> out.add(path to value)
            is JLit -> Unit
        }
    }

    fun collectKeys(
        value: Json,
        out: MutableSet<String>,
    ) {
        when (value) {
            is JObj -> {
                value.members.forEach { (k, c) ->
                    out.add(k)
                    collectKeys(c, out)
                }
            }

            is JArr -> {
                value.items.forEach { collectKeys(it, out) }
            }

            is JStr, is JLit -> {}
        }
    }

    fun strings(
        value: Json,
        key: String,
        out: MutableList<Pair<String, JStr>>,
    ) {
        when (value) {
            is JObj -> value.members.forEach { (k, c) -> strings(c, k, out) }
            is JArr -> value.items.forEach { strings(it, key, out) }
            is JStr -> out.add(key to value)
            is JLit -> Unit
        }
    }
}
