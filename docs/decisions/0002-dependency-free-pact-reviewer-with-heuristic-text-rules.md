# Dependency-free pact reviewer with heuristic text rules

Status: accepted (generated, pending human review)

## Context

The pact-review CLI must read pact JSON v3/v4 and Kotlin/Java sources deterministically, without network, environment reads or running the analysed code, and no dependencies are allowed.

## Decision

Implement a small strict JSON parser (depth limit 64, 2 MiB per file, 5000 files) that tracks line numbers, and apply line and regex based heuristics to sources. Rules are split into pact JSON rules, source rules and a cross-file provider rule. Findings are sorted and rendered by hand to JSON and Markdown so output is byte-identical across runs.

## Consequences

The tool is self-contained and stable, but the rules are heuristics: R03 needs consumer sources in the scan, R05 reports consumer-only trees, and sources are not parsed as Kotlin or Java. Invalid pact JSON is treated as an input error with exit code 2.
