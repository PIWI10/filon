#!/usr/bin/env bash
# Build one jar per supported Minecraft version (one file per version in versions/).
#
#   ./build-all.sh            build + unit tests for every version
#   ./build-all.sh 26.3 26.4  only these versions
#
# The jars end up in build/libs/filon-<version>+mc<minecraft>.jar.
set -euo pipefail
cd "$(dirname "$0")"

if [ "$#" -gt 0 ]; then
	versions=("$@")
else
	versions=()
	for file in versions/*.properties; do
		name=${file##*/}
		versions+=("${name%.properties}")
	done
fi

for mc in "${versions[@]}"; do
	echo "==> Minecraft $mc"
	./gradlew build -Pmc="$mc" --console=plain
done

echo
echo "Jars:"
ls -1 build/libs/*.jar
