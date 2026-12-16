#!/usr/bin/env bash
# Installs the BoxLang modules the Orders API needs into <cloud>/src/resources/boxlang_modules.
# Usage: scripts/install-modules.sh aws|azure|google
# Equivalent to `install-bx-module bx-derby bx-ai` if you have the BoxLang CLI tools.
set -euo pipefail
CLOUD="${1:?usage: install-modules.sh aws|azure|google}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/$CLOUD/src/resources/boxlang_modules"
BASE="https://downloads.ortussolutions.com/ortussolutions/boxlang-modules"
MODULES=( "bx-derby:1.1.0" "bx-ai:3.8.0" )
mkdir -p "$DEST"
for m in "${MODULES[@]}"; do
	name="${m%%:*}"; ver="${m##*:}"
	[ -d "$DEST/$name" ] && { echo "$name already installed"; continue; }
	tmp="$(mktemp -d)"
	curl -fsSL "$BASE/$name/$ver/$name-$ver.zip" -o "$tmp/m.zip"
	mkdir -p "$DEST/$name" && unzip -q "$tmp/m.zip" -d "$DEST/$name"
	rm -rf "$tmp"
	echo "installed $name $ver"
done
