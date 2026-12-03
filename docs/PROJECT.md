# Project record

## Objective

Write and review consumer-provider contract tests (Pact style) for Kotlin/Java services: interactions, matchers, provider states and verification. Reads sources and pact JSON files

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 1663622 / 163958 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.7127 |

## Factory run sk092 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4366 | 98323 | 0 | 7259 | 0.4963 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 38 | 14931 | 38965 | 507761 | 0.3348 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 16 | 1224 | 11513 | 140731 | 0.0857 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 14 | 1082 | 9336 | 119848 | 0.0829 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 6 | 1575 | 9728 | 44206 | 0.0445 |
| 2026-12-03 | fix-4 | claude-sonnet-5-5 | no | 32 | 40250 | 71444 | 800875 | 0.6613 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 38470 | 6573 | 0 | 0 | 0.0071 |

Total: $1.7127. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
