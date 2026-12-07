#!/usr/bin/env bash
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
SCRIPT="$here/next-release-index.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

assert_index() {
	local expected="$1" content="$2" file="$tmp/tags"
	printf '%s\n' "$content" > "$file"
	local actual
	actual=$(bash "$SCRIPT" "$file")
	if [ "$actual" != "$expected" ]; then
		echo "FAIL: expected $expected, got $actual for: $content" >&2
		exit 1
	fi
}

assert_index 1 ""
assert_index 13 $'v26.2-1\nv26.2-3\nv26.2-12\nv26.2-rc\nv1.5.42-26.2'
assert_index 10 'v26.2-9'

echo "next-release-index tests passed"
