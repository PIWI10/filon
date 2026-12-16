#!/usr/bin/env bash
# Build the README animation (docs/demo.gif) from the frames the in-game test takes in scene 5.
#
#   FILON_DEMO_FRAMES=1 scripts/ingame.sh 26.4   # plays the test and keeps one frame every 2 ticks
#   scripts/demo-gif.sh [frames dir] [output]     # default: build/ingame/26.4 → docs/demo.gif
#
# The frames are real game captures: a client mining against a dedicated server without the mod.
set -euo pipefail
cd "$(dirname "$0")/.."

frames=${1:-build/ingame/26.4}
output=${2:-docs/demo.gif}
count=$(ls "$frames"/demo-frame-*.png 2>/dev/null | wc -l)
if [ "$count" -eq 0 ]; then
	echo "No demo-frame-*.png in $frames: run FILON_DEMO_FRAMES=1 scripts/ingame.sh first" >&2
	exit 1
fi

# 10 captures per second of game time, played at 15 fps; two-pass palette for clean colours.
filters="fps=15,scale=720:-1:flags=lanczos"
ffmpeg -loglevel error -y -framerate 15 -pattern_type glob -i "$frames/demo-frame-*.png" \
	-vf "$filters,split[a][b];[a]palettegen=max_colors=160:stats_mode=diff[p];[b][p]paletteuse=dither=sierra2_4a:diff_mode=rectangle" \
	-loop 0 "$output"
echo "$output: $count frames, $(du -h "$output" | cut -f1)"
