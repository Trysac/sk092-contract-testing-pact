package io.github.trysac.contract_testing_pact

import java.io.PrintStream
import java.nio.file.Path

/** Command line driver of `pact-review lint <path> [--format json|md]`. */
public object Cli {
    /** Usage line printed on a usage error. */
    public const val USAGE: String = "usage: pact-review lint <path> [--format json|md]"

    /** Exit code when nothing is found. */
    public const val EXIT_OK: Int = 0

    /** Exit code when at least one finding is reported. */
    public const val EXIT_FINDINGS: Int = 1

    /** Exit code on a usage or input error. */
    public const val EXIT_USAGE: Int = 2
    private const val MAX_SHOWN = 40

    private enum class Format { JSON, MD }

    private class Options(
        val path: String,
        val format: Format,
    )

    /**
     * Runs the command with [args]; the report goes to [out], diagnostics to [err].
     * Returns the exit code: 0 no findings, 1 findings, 2 usage or input error.
     */
    public fun run(
        args: List<String>,
        out: PrintStream,
        err: PrintStream,
    ): Int =
        try {
            execute(args, out)
        } catch (e: PactReviewException) {
            err.print("pact-review: ${e.code}: ${e.message}\n$USAGE\n")
            EXIT_USAGE
        }

    private fun execute(
        args: List<String>,
        out: PrintStream,
    ): Int {
        val options = parse(args)
        val files = Scanner.collect(Path.of(options.path))
        val findings = Analyzer.analyze(files)
        out.print(
            if (options.format ==
                Format.JSON
            ) {
                Report.json(findings, files.size)
            } else {
                Report.markdown(findings, files.size)
            },
        )
        return if (findings.isEmpty()) EXIT_OK else EXIT_FINDINGS
    }

    private fun usage(message: String): Nothing = throw PactReviewException("USAGE", message)

    private fun parse(args: List<String>): Options {
        if (args.firstOrNull() != "lint") usage("expected the command 'lint'")
        var path: String? = null
        var format = Format.MD
        var i = 1
        while (i < args.size) {
            val arg = args[i]
            if (arg == "--format") {
                format = parseFormat(args.getOrNull(i + 1))
                i += 2
            } else {
                if (arg.startsWith("--") || path != null) usage("unexpected argument: ${arg.take(MAX_SHOWN)}")
                path = arg
                i++
            }
        }
        return Options(path ?: usage("missing <path>"), format)
    }

    private fun parseFormat(value: String?): Format =
        when (value) {
            "json" -> Format.JSON
            "md" -> Format.MD
            else -> usage("--format needs json or md")
        }
}
