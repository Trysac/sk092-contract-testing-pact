#!/bin/sh
# Lite lint: SK092-R01 and SK092-R05 on a file or directory. Exit 0 clean, 1 findings, 2 usage.
here=$(dirname "$0")
if [ "$#" -ne 1 ] || [ ! -e "$1" ]; then
  echo "usage: lint.sh <path>" >&2
  exit 2
fi
files=$(find "$1" -type f \( -name '*.pact.json' -o -name '*.kt' -o -name '*.java' \) | LC_ALL=C sort)
out=$( {
  if [ -n "$files" ]; then
    printf '%s\n' "$files" | while IFS= read -r file; do
      case "$file" in
        *.pact.json) awk -f "$here/r01.awk" "$file" ;;
        *) if grep -q -F 'uponReceiving(' "$file"; then awk -f "$here/r01.awk" "$file"; fi ;;
      esac
    done
  fi
  sh "$here/r05.sh" "$1"
} )
if [ -n "$out" ]; then
  printf '%s\n' "$out"
  exit 1
fi
exit 0
