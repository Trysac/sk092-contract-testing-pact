# SK092-R01 (lite): literal date, time or UUID where a type matcher belongs.
# Heuristic, data only, never executed on the analysed code. Usage: awk -f r01.awk <file>
BEGIN {
  d = "[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]"
  h = "[0-9a-fA-F]"
  u = h h h h h h h h "-" h h h h "-" h h h h "-" h h h h "-" h h h h h h h h h h h h
  quoted = "\"(" d "([T ][0-9:.]*Z?)?|" u ")\""
}
{
  line = $0
  if (FILENAME ~ /\.pact\.json$/) {
    if (line ~ quoted) {
      print FILENAME ":" FNR ": SK092-R01 literal date or id; use a type or regex matcher"
    }
  } else if (line !~ /^[ \t]*(\/\/|\*)/ && line ~ /stringValue\(|\.body\(|\\"/ && line !~ /stringType|datetime|date\(|timestamp|uuid\(|stringMatcher|[Rr]egex/ && (line ~ d || line ~ u)) {
    print FILENAME ":" FNR ": SK092-R01 literal date or id in a contract body; use a type or regex matcher"
  }
}
