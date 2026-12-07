#!/usr/bin/env bash
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
SCRIPT="$here/stage-release-assets.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/src" "$tmp/dst"

printf 'normal' > "$tmp/src/sophisticatedcore-26.2-1.5.42.jar"
printf 'debug' > "$tmp/src/sophisticatedcore-26.2-1.5.42-debug.jar"
printf 'sources' > "$tmp/src/sophisticatedcore-26.2-1.5.42-sources.jar"

bash "$SCRIPT" "$tmp/src" "$tmp/dst" sophisticatedcore sophisticated-core 26.2-1.5.42 7

check() {
	local src="$1" dst="$2"
	[ -f "$dst" ] || { echo "FAIL: missing $dst" >&2; exit 1; }
	cmp -s "$src" "$dst" || { echo "FAIL: wrong content in $dst" >&2; exit 1; }
}

check "$tmp/src/sophisticatedcore-26.2-1.5.42.jar" "$tmp/dst/sophisticated-core-v26.2-7.jar"
check "$tmp/src/sophisticatedcore-26.2-1.5.42-debug.jar" "$tmp/dst/sophisticated-core-v26.2-7-debug.jar"
check "$tmp/src/sophisticatedcore-26.2-1.5.42-sources.jar" "$tmp/dst/sophisticated-core-v26.2-7-sources.jar"

count=$(find "$tmp/dst" -type f | wc -l | tr -d ' ')
[ "$count" = 3 ] || { echo "FAIL: expected 3 assets, got $count" >&2; exit 1; }

for f in sophisticatedcore-26.2-1.5.42.jar sophisticatedcore-26.2-1.5.42-debug.jar sophisticatedcore-26.2-1.5.42-sources.jar; do
	[ -f "$tmp/src/$f" ] || { echo "FAIL: source $f was modified" >&2; exit 1; }
done

echo "stage-release-assets tests passed"
