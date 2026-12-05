#!/usr/bin/env bash
# Render the timbre bench offline. WAVs and scores live in timbre_test/,
# which is ignored by Git. The final CSV is written to dev-docs/.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TEST_DIR="$ROOT/timbre_test"
SILENCE="$TEST_DIR/silence.wav"

mkdir -p "$TEST_DIR/score" "$TEST_DIR/wav"

if [ ! -f "$SILENCE" ]; then
	sox -n -r 48000 -c 2 "$SILENCE" trim 0 10
fi

sclang "$ROOT/DevTest/timbre-bench.scd"

for score in "$TEST_DIR"/score/*.osc; do
	base="$(basename "$score" .osc)"
	out="$TEST_DIR/wav/$base.wav"
	log="$TEST_DIR/wav/$base.log"

	echo "Rendering $base"
	scsynth -N "$score" "$SILENCE" "$out" 48000 WAV int16 -o 2 -i 2 >"$log" 2>&1

	if [ ! -s "$out" ]; then
		echo "No output for $base; see $log" >&2
		exit 1
	fi
done

python3 "$ROOT/DevTest/timbre-analyze.py"
