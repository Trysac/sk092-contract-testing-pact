package io.github.trysac.contract_testing_pact

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** A source or contract file read for analysis; [path] uses `/` separators. */
internal data class InputFile(
    val path: String,
    val text: String,
)

/** Collects `*.pact.json`, `*.kt` and `*.java` files in a stable order, with size limits. */
internal object Scanner {
    const val MAX_FILES = 5000
    const val MAX_BYTES = 2_097_152L
    private val SKIPPED = setOf("build", "node_modules", ".git", ".gradle")
    private val SUFFIXES = listOf(".pact.json", ".kt", ".java")

    fun collect(
        root: Path,
        maxFiles: Int = MAX_FILES,
        maxBytes: Long = MAX_BYTES,
    ): List<InputFile> {
        if (!Files.exists(root)) throw PactReviewException("USAGE", "path does not exist: $root")
        val paths = select(root).sortedBy { name(root, it) }
        if (paths.size > maxFiles) throw PactReviewException("TOO_MANY_FILES", "more than $maxFiles input files")
        return paths.map { read(it, name(root, it), maxBytes) }
    }

    private fun select(root: Path): List<Path> =
        when {
            Files.isDirectory(root) -> walk(root)
            isInput(root) -> listOf(root)
            else -> throw PactReviewException("USAGE", "unsupported file type: ${root.fileName}")
        }

    private fun isInput(path: Path): Boolean = SUFFIXES.any { path.fileName.toString().endsWith(it) }

    private fun name(
        root: Path,
        path: Path,
    ): String = if (root == path) path.fileName.toString() else root.relativize(path).joinToString("/")

    private fun skipped(
        root: Path,
        path: Path,
    ): Boolean =
        root
            .relativize(path)
            .toList()
            .dropLast(1)
            .any { it.toString() in SKIPPED }

    private fun walk(root: Path): List<Path> =
        try {
            Files.walk(root).use { stream ->
                stream.filter { Files.isRegularFile(it) && isInput(it) && !skipped(root, it) }.toList()
            }
        } catch (e: IOException) {
            throw PactReviewException("IO", "cannot list directory: $root", e)
        }

    private fun read(
        path: Path,
        label: String,
        maxBytes: Long,
    ): InputFile =
        try {
            if (Files.size(path) > maxBytes) {
                throw PactReviewException("TOO_LARGE", "$label exceeds $maxBytes bytes")
            }
            InputFile(label, Files.readString(path))
        } catch (e: IOException) {
            throw PactReviewException("IO", "cannot read $label", e)
        }
}
