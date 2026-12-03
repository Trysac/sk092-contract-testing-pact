package io.github.trysac.contract_testing_pact

/** Deterministic renderers of the findings. */
internal object Report {
    fun json(
        findings: List<Finding>,
        files: Int,
    ): String =
        buildString {
            append("{\n  \"tool\": \"pact-review\",\n  \"files_scanned\": ").append(files)
            append(",\n  \"total\": ").append(findings.size)
            append(",\n  \"findings\": [")
            findings.forEachIndexed { index, f ->
                append(if (index == 0) "\n" else ",\n")
                append("    {\"file\": ${quote(f.file)}, \"line\": ${f.line}, \"rule\": ${quote(f.rule)}, ")
                append("\"severity\": ${quote(f.severity)}, \"message\": ${quote(f.message)}}")
            }
            append(if (findings.isEmpty()) "]\n}\n" else "\n  ]\n}\n")
        }

    fun markdown(
        findings: List<Finding>,
        files: Int,
    ): String =
        buildString {
            append("# pact-review report\n\nFiles scanned: $files\nFindings: ${findings.size}\n\n")
            if (findings.isEmpty()) {
                append("No findings.\n")
            } else {
                append("| Rule | Severity | Location | Message |\n|---|---|---|---|\n")
                for (f in findings) {
                    append("| ${f.rule} | ${f.severity} | `${cell(f.file)}:${f.line}` | ${cell(f.message)} |\n")
                }
            }
        }

    private fun cell(text: String): String = text.replace("|", "\\|").replace("\n", " ")

    fun quote(text: String): String =
        buildString {
            append('"')
            for (c in text) {
                when {
                    c == '"' -> append("\\\"")
                    c == '\\' -> append("\\\\")
                    c == '\n' -> append("\\n")
                    c == '\r' -> append("\\r")
                    c == '\t' -> append("\\t")
                    c < ' ' -> append("\\u%04x".format(c.code))
                    else -> append(c)
                }
            }
            append('"')
        }
}
