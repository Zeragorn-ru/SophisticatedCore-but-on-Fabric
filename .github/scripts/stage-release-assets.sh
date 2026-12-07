#!/usr/bin/env bash
set -euo pipefail

src=$1
dst=$2
artifact=$3
prefix=$4
version=$5
index=$6

mkdir -p "$dst"

for suffix in "" "-debug" "-sources"; do
	source_file="${src}/${artifact}-${version}${suffix}.jar"
	target_file="${dst}/${prefix}-v26.2-${index}${suffix}.jar"
	if [ ! -f "$source_file" ]; then
		echo "Missing expected artifact: $source_file" >&2
		exit 1
	fi
	cp "$source_file" "$target_file"
done
