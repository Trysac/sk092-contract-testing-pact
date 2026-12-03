# Rules

All rules are heuristics over text and JSON; they never execute code. Findings are hints to review.

## SK092-R01

**What:** a literal date, time or UUID in a request or response body where a type or regex matcher
belongs (pact JSON bodies without a covering `matchingRules` entry; Kotlin/Java `.body(` and
`stringValue(` lines).
**Why:** a literal makes the provider reproduce the exact value, so the contract breaks on harmless changes.
**Fix:** use a type, `datetime` or regex matcher with an example value.
**Caveat:** only dates, times and UUIDs are recognised; other literals are not flagged.

## SK092-R02

**What:** an interaction without a provider state (`providerStates` or `providerState` in JSON, no
`given(` within three lines before `uponReceiving(` in code).
**Why:** the provider cannot set up the data the interaction needs.
**Fix:** add `.given("...")` or `providerStates` and implement it on the provider.
**Caveat:** a state declared far from the interaction in code is not seen.

## SK092-R03

**What:** a response body field of a pact JSON file that no scanned consumer Kotlin/Java source uses.
**Why:** unused fields over-specify the contract and block provider changes.
**Fix:** remove the field or use it in the consumer.
**Caveat:** runs only when consumer sources are scanned; contract-definition lines are ignored;
names are compared ignoring case, underscores and `get`/`set`/`is` prefixes.

## SK092-R04

**What:** a contract (pact file or consumer source) with no 4xx or 5xx response.
**Why:** only the happy path is protected.
**Fix:** add an interaction for an error such as 404.
**Caveat:** judged per file; an error case kept in another file is not seen.

## SK092-R05

**What:** a provider named by a pact file or `@Pact(provider = "...")` with no verification test
(`PactVerificationContext`, `@PactFolder`, `@PactBroker`, `@PactUrl`, `ProviderVerifier`,
`verifyInteraction`) mentioning its name in the scanned sources.
**Why:** an unverified contract protects nothing.
**Fix:** add a provider verification test annotated with `@Provider("name")`.
**Caveat:** scanning only a consumer repository reports R05 because the provider lives elsewhere.

## SK092-R06

**What:** real-looking sensitive data: an e-mail address outside reserved domains, a JSON Web Token,
a cloud access key id, a payment card number (Luhn valid), a national id number, or a long
high-entropy value under a key such as `password`, `token` or `authorization`.
**Why:** contracts are committed and shared. The value is never printed in the finding.
**Fix:** use invented values and `example.com` addresses.
**Caveat:** test card numbers are flagged as well.
