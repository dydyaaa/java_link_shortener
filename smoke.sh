#!/usr/bin/env bash
set -euo pipefail
output=$(printf 'create https://example.org 2\nlist\nexit\n' |
  docker run --rm -i "$1")
printf '%s\n' "$output"
grep -E 'clck.ru/[[:alnum:]]+ -> https://example[.]org .*0/2' <<< "$output"
