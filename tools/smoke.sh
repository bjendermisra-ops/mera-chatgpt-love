#!/usr/bin/env bash
set -euo pipefail
engine=$(realpath "$1")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
url=https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4
curl -fsSL "$url" -o source.mp4
run_media(){
  python "$engine" --compat-options no-certifi --no-playlist --playlist-items 1 --socket-timeout 20 --retries 2 --no-update --restrict-filenames "$@" "$url"
}
run_media -f 'bv*+ba/b' -o 'video.%(ext)s'
cmp source.mp4 video.mp4
for extension in mp3 m4a; do
  run_media -f 'ba/b' -x --audio-format "$extension" -o "$extension.%(ext)s"
  ffprobe -v error -show_entries stream=codec_name "$extension.$extension"
done
