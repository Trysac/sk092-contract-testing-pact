package io.github.trysac.contract_testing_pact

import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.PrintStream
import kotlin.system.exitProcess

/** Entry point of the `pact-review` command line. */
public fun main(args: Array<String>) {
    val out = PrintStream(FileOutputStream(FileDescriptor.out), false, Charsets.UTF_8)
    val err = PrintStream(FileOutputStream(FileDescriptor.err), false, Charsets.UTF_8)
    val code = Cli.run(args.toList(), out, err)
    out.flush()
    err.flush()
    exitProcess(code)
}
