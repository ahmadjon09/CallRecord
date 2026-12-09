#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BRAND="$ROOT/docs/branding"

render_png() {
  local source="$1" output="$2" width="$3" height="$4"
  mkdir -p "$(dirname "$output")"
  if command -v rsvg-convert >/dev/null 2>&1; then
    rsvg-convert -w "$width" -h "$height" -o "$output" "$source"
  elif command -v inkscape >/dev/null 2>&1; then
    inkscape "$source" --export-type=png --export-filename="$output" --export-width="$width" --export-height="$height" >/dev/null
  elif command -v convert >/dev/null 2>&1; then
    convert -background none -density 192 "$source" -resize "${width}x${height}!" "$output"
  else
    echo "Install rsvg-convert, Inkscape, or ImageMagick to rasterize SVG assets." >&2
    exit 1
  fi
}

render_png "$BRAND/logo-mark.svg" "$BRAND/icon.png" 512 512
render_png "$BRAND/social-preview.svg" "$BRAND/social-preview.png" 1280 640
render_png "$BRAND/readme-banner.svg" "$BRAND/readme-banner.png" 1280 320
render_png "$BRAND/featureGraphic.svg" "$BRAND/featureGraphic.png" 1024 500

for entry in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  density="${entry%%:*}"
  size="${entry##*:}"
  render_png "$BRAND/logo-mark.svg" "$ROOT/app/src/main/res/mipmap-$density/ic_launcher.png" "$size" "$size"
done

echo "Brand assets generated. Adaptive VectorDrawable sources remain in app/src/main/res/drawable."
