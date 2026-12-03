package io.github.trysac.contract_testing_pact

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class DocsTest {
    private fun read(path: String): String = Files.readString(Path.of(path))

    @Test
    fun readmeHasRequiredSectionsWithinSeventyLines() {
        val readme = read("README.md")
        assertTrue(readme.trimEnd().lines().size <= 70)
        for (heading in listOf("## Install", "## Usage", "## Exit codes")) {
            assertTrue(readme.contains(heading), heading)
        }
        assertTrue(readme.contains("pact-review"))
        assertTrue(readme.contains("--format json"))
        assertTrue(readme.contains("--format md"))
    }

    @Test
    fun docsDescribeEveryRule() {
        assertTrue(read("docs/usage.md").contains("--format"))
        val rules = read("docs/rules.md")
        for (n in 1..6) {
            assertTrue(rules.contains("## SK092-R0$n"), "R0$n")
        }
    }

    @Test
    fun publicDocsDoNotReferencePrivatePack() {
        val readme = read("README.md")
        for (private in listOf("pro/contract-testing-pact/", "templates/report.md", "pro/listing.md")) {
            assertTrue(!readme.contains(private), private)
        }
    }

    @Test
    fun liteSkillUsesTheDescriptionVerbatim() {
        val skill = read("skill/contract-testing-pact/SKILL.md")
        val description =
            "Write and review consumer-provider contract tests (Pact style) for Kotlin/Java services: " +
                "interactions, matchers, provider states and verification. Reads sources and pact JSON files. " +
                "Use when writing consumer contracts or verifying a provider against them."
        assertTrue(skill.contains("name: contract-testing-pact"))
        assertTrue(skill.contains("description: \"$description\""))
    }
}
