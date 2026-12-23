#!/usr/bin/env bash
# Makes the trailer from nothing: trailer/spellcast_trailer_{vertical,horizontal}.mp4
#
#   trailer/make.sh setup       downloads the narrator (Kokoro, ~340 MB) into trailer/build
#   trailer/make.sh sound       narration, music, the game's sounds, and the mix
#   trailer/make.sh video [vertical|horizontal] [shot,shot...]   renders the shots (all by default)
#   trailer/make.sh join        cuts the shots together with the sound
#   trailer/make.sh all         everything, in order
#   trailer/make.sh preview [vertical|horizontal] [shots]        small pictures to look at, in a minute
#
# Needs: the Android build of the game (gradle, JDK 17, SDK), ffmpeg with libx264, Python 3.10+.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
build="$here/build"; mkdir -p "$build"
py="$build/venv/bin/python"
forks="${FORKS:-3}"

render() { # mode format shots
  local out="$build/$1_$2"; mkdir -p "$out"
  local only=(); [ -n "${3:-}" ] && only=("-Dtrailer.only=$3")
  (cd "$here/.." && "${GRADLE:-gradle}" :shared:testDebugUnitTest --tests '*.TrailerRender*' --rerun -q -Dtest.forks="$forks" \
    -Dtrailer.run="$(date +%s)" -Dtrailer.mode="$1" -Dtrailer.format="$2" -Dtrailer.every="${EVERY:-12}" -Dtrailer.out="$out" ${only[@]+"${only[@]}"})
}

setup() {
  python3 -m venv "$build/venv"
  "$py" -m pip -q install numpy scipy soundfile kokoro-onnx
  local at=https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0
  for f in kokoro-v1.0.onnx voices-v1.0.bin; do [ -s "$build/$f" ] || curl -fL -o "$build/$f" "$at/$f"; done
}

sound() {
  cd "$here"
  "$py" voice.py "$build" "$build/voice.npy" & local a=$!
  "$py" music.py "$build/music.npy" & local b=$!
  wait $a; wait $b
  render sound vertical
  "$py" mix.py "$build/sound_vertical" "$build/music.npy" "$build/voice.npy" "$build/mix.wav"
}

join() {
  local order; order="$(grep -oE '(Opening\(0f|(Card|SpellShot|ComboShot|TripleShot|BossShot|Heroes|Phones|Finale)\("[a-z_0-9]+")' "$here/../shared/src/androidUnitTest/kotlin/com/spellcast/duel/trailer/TrailerShots.kt" | sed -E 's/Opening\(0f/"opening"/; s/.*"([a-z_0-9]+)"/\1/')"
  for f in "$@"; do
    local dir="$build/video_$f"
    for s in $order; do echo "file '$dir/$s.mp4'"; done > "$dir/list.txt"
    # Two passes keep the size where it should be: about 40 MB for 45 s.
    local v=(-c:v libx264 -preset veryfast -profile:v high -pix_fmt yuv420p -b:v "${RATE:-7000k}" -maxrate 14000k -bufsize 14000k -g 120 -colorspace bt709 -color_primaries bt709 -color_trc bt709)
    ffmpeg -y -loglevel error -f concat -safe 0 -i "$dir/list.txt" "${v[@]}" -pass 1 -passlogfile "$dir/pass" -an -f null /dev/null
    ffmpeg -y -loglevel error -f concat -safe 0 -i "$dir/list.txt" -i "$build/mix.wav" "${v[@]}" -pass 2 -passlogfile "$dir/pass" \
      -c:a aac -b:a 256k -map 0:v -map 1:a -movflags +faststart -metadata title="Spellcast - Official Trailer" "$here/spellcast_trailer_$f.mp4"
    ls -la "$here/spellcast_trailer_$f.mp4"
  done
}

case "${1:-all}" in
  setup) setup ;;
  sound) sound ;;
  video) render video "${2:-vertical}" "${3:-}" ;;
  preview) render preview "${2:-vertical}" "${3:-}" ;;
  join) if [ $# -gt 1 ]; then join "${@:2}"; else join vertical horizontal; fi ;;
  all) setup; sound; render video vertical; render video horizontal; join vertical horizontal ;;
  *) sed -n 2,11p "$0"; exit 1 ;;
esac
