# contract-testing-pact

Write and review consumer-provider contract tests (Pact style) for Kotlin/Java services.
`pact-review` reads `*.pact.json` (v2, v3, v4), `*.kt` and `*.java` files and reports
interactions, matchers, provider states and verification problems. It is deterministic,
uses no network, reads no environment variables and never runs the analysed code.

## Install

Build the library jar with Gradle, then run the main class with the Kotlin standard library:

```
java scripts/Gradle.java jar
java -cp build/libs/contract-testing-pact-0.1.0.jar:kotlin-stdlib.jar \
  io.github.trysac.contract_testing_pact.MainKt lint <path>
```

The examples below call it as `pact-review` (an alias for that command). The free Lite skill in
`skill/contract-testing-pact/` needs no build: it is plain `sh` and `awk`.

## Use it in an agent

The skill is the folder `skill/contract-testing-pact/`. Copy it to where your agent looks for skills; for Claude Code:

```sh
git clone --depth 1 https://github.com/Trysac/sk092-contract-testing-pact.git
mkdir -p ~/.claude/skills
cp -r sk092-contract-testing-pact/skill/contract-testing-pact ~/.claude/skills/
```

Start a new session and ask for the task ("Write a consumer contract.") or call it by name: `/contract-testing-pact`.

## Usage

`pact-review lint <path> [--format json|md]`, where `<path>` is a file or a directory. The default
format is `--format md`; `--format json` prints machine-readable output.

```
$ pact-review lint web.pact.json
# pact-review report

Files scanned: 1
Findings: 3

| Rule | Severity | Location | Message |
|---|---|---|---|
| SK092-R05 | error | `web.pact.json:1` | provider 'orders-api' has no verification test in the scanned sources |
| SK092-R02 | warning | `web.pact.json:4` | interaction 'get order' has no provider state; add providerStates (given) |
| SK092-R04 | warning | `web.pact.json:4` | no error response (4xx/5xx) in this contract; add a failure interaction |
```

Rules: R01 literal where a type matcher belongs, R02 no provider state, R03 unused contract
fields, R04 no 4xx/5xx case, R05 provider without verification test, R06 real sensitive data.
See `docs/rules.md` and `docs/usage.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | at least one finding |
| 2 | usage error, unreadable input or invalid pact JSON |

## License

MIT.
