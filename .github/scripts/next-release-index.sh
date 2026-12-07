#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -ge 1 ]; then
	tags=$(cat "$1")
else
	tags=$(git tag -l 'v26.2-*')
fi

max=$(printf '%s\n' "$tags" | grep -oE '^v26\.2-[0-9]+$' | sed 's/^v26\.2-//' | sort -n | tail -1 || true)

if [ -z "$max" ]; then
	printf '1\n'
else
	printf '%d\n' "$((max + 1))"
fi
