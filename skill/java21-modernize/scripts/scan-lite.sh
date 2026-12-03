#!/bin/sh
set -eu

if [ "$#" -lt 1 ]; then
  echo "usage: scan-lite.sh <path>" >&2
  exit 2
fi

target_path="$1"
if [ ! -e "$target_path" ]; then
  echo "error: path does not exist: $target_path" >&2
  exit 2
fi

found=0

scan_one_file() {
  file="$1"

  if grep -q -E '@(Entity|Table|MappedSuperclass|Embeddable)' "$file"; then
    line_num=$(grep -n -E 'class [A-Za-z_][A-Za-z0-9_]*' "$file" | head -n 1 | cut -d: -f1)
    if [ -n "$line_num" ]; then
      echo "$file:$line_num: SK034-R07 [safety: unsafe] JPA/ORM entity must not be converted to a record"
      found=1
    fi
  elif grep -q -E 'final class [A-Za-z_][A-Za-z0-9_]*' "$file" && grep -q -E 'private final ' "$file"; then
    if ! grep -q -E 'void set[A-Z]' "$file"; then
      line_num=$(grep -n -E 'final class [A-Za-z_][A-Za-z0-9_]*' "$file" | head -n 1 | cut -d: -f1)
      echo "$file:$line_num: SK034-R01 [safety: safe] immutable final POJO convertible to record"
      found=1
    fi
  fi

  inst_line=$(grep -n -E 'if[[:space:]]*\([A-Za-z_][A-Za-z0-9_]*[[:space:]]+instanceof[[:space:]]+[A-Za-z_][A-Za-z0-9_]*\)' "$file" | head -n 1 | cut -d: -f1 || true)
  if [ -n "$inst_line" ]; then
    echo "$file:$inst_line: SK034-R02 [safety: safe] instanceof check convertible to pattern matching"
    found=1
  fi

  if grep -q -E 'switch[[:space:]]*\(' "$file" && grep -q -E 'break;' "$file"; then
    sw_line=$(grep -n -E 'switch[[:space:]]*\(' "$file" | head -n 1 | cut -d: -f1)
    echo "$file:$sw_line: SK034-R03 [safety: safe] switch statement with break convertible to switch expression"
    found=1
  fi

  if grep -q -E 'Executors\.new(Fixed|Cached)ThreadPool' "$file"; then
    pool_line=$(grep -n -E 'Executors\.new(Fixed|Cached)ThreadPool' "$file" | head -n 1 | cut -d: -f1)
    echo "$file:$pool_line: SK034-R05 [safety: review] fixed or cached thread pool candidate for virtual threads"
    found=1
  fi

  if grep -q -E 'synchronized' "$file" && grep -q -E '(Socket|HttpClient|getOutputStream|getInputStream|Thread\.sleep|openStream)' "$file"; then
    sync_line=$(grep -n -E 'synchronized' "$file" | head -n 1 | cut -d: -f1)
    echo "$file:$sync_line: SK034-R06 [safety: unsafe] synchronized block with blocking I/O risks virtual thread pinning"
    found=1
  fi

  if grep -q '\\n"[[:space:]]*+' "$file"; then
    tb_line=$(grep -n '\\n"[[:space:]]*+' "$file" | head -n 1 | cut -d: -f1)
    echo "$file:$tb_line: SK034-R08 [safety: safe] multiline concatenated string convertible to text block"
    found=1
  fi
}

if [ -f "$target_path" ]; then
  case "$target_path" in
    *.java) scan_one_file "$target_path" ;;
  esac
else
  for file in $(find "$target_path" -type f -name '*.java' | sort); do
    scan_one_file "$file"
  done
fi

if [ "$found" -eq 1 ]; then
  exit 1
fi
exit 0
