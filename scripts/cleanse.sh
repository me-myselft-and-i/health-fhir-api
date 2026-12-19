#!/usr/bin/env bash
# De-identify a CSV by dropping PHI columns (matched case-insensitively by header name).
# Uses Python's csv module so quoted fields containing commas, quotes or newlines
# are handled correctly; a naive comma split could shift PHI into a kept column.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "Usage: $0 <input.csv> <output.csv>" >&2
  exit 1
fi

IN="$1"
OUT="$2"

if [[ ! -s "$IN" ]]; then
  echo "Input file missing or empty: $IN" >&2
  exit 1
fi
if [[ -e "$OUT" && "$(cd "$(dirname "$OUT")" && pwd)/$(basename "$OUT")" == "$(cd "$(dirname "$IN")" && pwd)/$(basename "$IN")" ]]; then
  echo "Output must differ from input" >&2
  exit 1
fi

# Columns to drop (case-insensitive, surrounding whitespace ignored)
DROP_REGEX='^(name|dob|date_of_birth|address|phone|ssn|sin)$'

# Write to a temp file and move into place, so a failure never leaves a partial output.
TMP="$(mktemp "${OUT}.XXXXXX")"
trap 'rm -f "$TMP"' EXIT

python3 -I - "$IN" "$TMP" "$DROP_REGEX" <<'PY'
import csv, re, sys

src, dst, drop_regex = sys.argv[1:4]
drop = re.compile(drop_regex, re.IGNORECASE)

with open(src, newline="", encoding="utf-8-sig") as fin:
    reader = csv.reader(fin)
    header = next(reader, None)
    if not header:
        sys.exit("Empty input")
    keep = [i for i, col in enumerate(header) if not drop.match(col.strip())]
    if not keep:
        print("No columns left after de-identification", file=sys.stderr)
        sys.exit(2)

    with open(dst, "w", newline="", encoding="utf-8") as fout:
        writer = csv.writer(fout)
        writer.writerow([header[i].strip() for i in keep])
        for lineno, row in enumerate(reader, start=2):
            if not row:
                continue
            if len(row) != len(header):
                # A ragged row means columns can't be trusted to line up; refuse rather than leak PHI.
                sys.exit(f"Row {lineno}: expected {len(header)} fields, got {len(row)}")
            writer.writerow([row[i] for i in keep])
PY

mv "$TMP" "$OUT"
trap - EXIT
echo "Wrote de-identified CSV to $OUT"
