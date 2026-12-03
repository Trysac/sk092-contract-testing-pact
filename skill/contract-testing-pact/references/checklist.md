# Contract checklist

## Consumer side

- Each interaction uses a provider state (`given`).
- Dates, ids and timestamps use type, `datetime` or regex matchers, not literals (R01).
- The body lists only fields the consumer reads (R03).
- At least one error case (404, 409, 500) is covered (R04).
- No real e-mail addresses, tokens or card numbers (R06).

## Provider side

- A verification test exists for each provider named in a contract (R05).
- Every provider state has a setup handler.
- The verification reads the contracts from a local folder.

## Lite scope

The Lite scripts cover R01 and R05. The other rules are reviewed by hand with this list.
