#!/bin/sh
# SK092-R05 (lite): contracts whose provider has no verification test in the tree.
# Heuristic: any verification token in a Kotlin or Java file counts as verification.
if [ "$#" -ne 1 ] || [ ! -e "$1" ]; then
  echo "usage: r05.sh <path>" >&2
  exit 2
fi
contracts=$( { find "$1" -type f -name '*.pact.json' -exec grep -l -F '"provider"' {} + ; find "$1" -type f \( -name '*.kt' -o -name '*.java' \) -exec grep -l -F '@Pact(' {} + ; } 2>/dev/null | LC_ALL=C sort)
verifiers=$(find "$1" -type f \( -name '*.kt' -o -name '*.java' \) -exec grep -l -E 'PactVerificationContext|PactVerificationInvocationContextProvider|@PactFolder|@PactBroker|@PactUrl|ProviderVerifier|verifyInteraction' {} + 2>/dev/null)
if [ -z "$contracts" ] || [ -n "$verifiers" ]; then
  exit 0
fi
printf '%s\n' "$contracts" | while IFS= read -r file; do
  printf '%s:1: SK092-R05 provider has no verification test in this tree\n' "$file"
done
exit 1
