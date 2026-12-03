# Usage

```
pact-review lint <path> [--format json|md]
```

- `<path>`: a file (`*.pact.json`, `*.kt`, `*.java`) or a directory scanned recursively. The folders
  `build`, `node_modules`, `.git` and `.gradle` are skipped. Files are read in sorted path order.
- `--format md` (default): a Markdown table. `--format json`: an object with `tool`,
  `files_scanned`, `total` and `findings` (`file`, `line`, `rule`, `severity`, `message`).
- Output is sorted by file, line, rule and message and is byte-identical across runs.

## Exit codes

- `0`: no findings.
- `1`: at least one finding.
- `2`: usage error (unknown command or option, missing path, unsupported file type), unreadable
  input, a file over 2 MiB, more than 5000 input files, or invalid or too deeply nested pact JSON
  (more than 64 levels). The error code (`USAGE`, `IO`, `TOO_LARGE`, `TOO_MANY_FILES`,
  `INVALID_JSON`, `TOO_DEEP`) is printed on stderr.

## Library

`Cli.run(args, out, err)` returns the exit code and is what the command line calls.
