#!/usr/bin/env bash
# The in-game test against a real Paper server (the software most public servers run).
#
#   scripts/paper.sh 26.4 [26.1.2 …]   for each version: start Paper, play the test, stop Paper
#   scripts/paper.sh start 26.4         only start it (CI starts it, plays, then stops it)
#   scripts/paper.sh stop 26.4
#
# Paper is downloaded from PaperMC's API (checksum verified) into build/paper/<mc>/ and runs offline
# on 127.0.0.1:25566 with RCON on 25575: the test drives it and asks it which blocks were really
# broken (execute if block …).
set -uo pipefail
cd "$(dirname "$0")/.."
agent="filon-test (github.com/PIWI10/filon)"

start() {
	local mc=$1 dir="build/paper/$1"
	mkdir -p "$dir"
	local info url sha name
	info=$(curl -fsS -A "$agent" "https://fill.papermc.io/v3/projects/paper/versions/$mc/builds/latest") || return 1
	url=$(jq -r '.downloads["server:default"].url' <<<"$info")
	sha=$(jq -r '.downloads["server:default"].checksums.sha256' <<<"$info")
	name=$(jq -r '.downloads["server:default"].name' <<<"$info")
	if [ ! -f "$dir/$name" ]; then
		curl -fsSL -A "$agent" -o "$dir/$name.part" "$url" && mv "$dir/$name.part" "$dir/$name" || return 1
	fi
	echo "$sha  $dir/$name" | sha256sum -c --quiet || { echo "Checksum mismatch for $name" >&2; return 1; }
	echo "eula=true" > "$dir/eula.txt"
	cat > "$dir/server.properties" <<'PROPS'
online-mode=false
white-list=false
enforce-whitelist=false
server-ip=127.0.0.1
server-port=25566
enable-rcon=true
rcon.port=25575
rcon.password=filon-test
broadcast-rcon-to-ops=false
spawn-protection=0
level-type=minecraft\:flat
generate-structures=false
spawn-monsters=false
difficulty=peaceful
view-distance=4
simulation-distance=4
PROPS
	echo "$name" > "$dir/build.txt"
	echo "==> Starting $name"
	: > "$dir/server.log"
	(cd "$dir" && exec java -Xmx2G -jar "$name" --nogui > server.log 2>&1) &
	echo $! > "$dir/paper.pid"
	for _ in $(seq 1 300); do
		grep -q 'Done (' "$dir/server.log" && return 0
		kill -0 "$(cat "$dir/paper.pid")" 2>/dev/null || break
		sleep 1
	done
	tail -40 "$dir/server.log"
	return 1
}

stop() {
	local dir="build/paper/$1"
	[ -f "$dir/paper.pid" ] || return 0
	local pid
	pid=$(cat "$dir/paper.pid")
	kill "$pid" 2>/dev/null
	for _ in $(seq 1 60); do
		kill -0 "$pid" 2>/dev/null || break
		sleep 1
	done
	rm -f "$dir/paper.pid"
}

case "${1:-}" in
	start) start "$2"; exit $? ;;
	stop) stop "$2"; exit 0 ;;
esac

versions=("$@")
[ "${#versions[@]}" -gt 0 ] || versions=(26.4)
status=0
for mc in "${versions[@]}"; do
	if start "$mc"; then
		FILON_PAPER=127.0.0.1:25566 FILON_RCON=127.0.0.1:25575:filon-test FILON_PAPER_BUILD=$(cat "build/paper/$mc/build.txt") \
			scripts/ingame.sh "$mc" || status=1
		mkdir -p "build/ingame/$mc"
		cp "build/paper/$mc/server.log" "build/ingame/$mc/paper-server.log" 2>/dev/null
	else
		status=1
	fi
	stop "$mc"
done
exit $status
