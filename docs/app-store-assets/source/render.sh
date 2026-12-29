#!/bin/bash
# HTML から App Store 用の PNG（透明部分なし）を書き出す。使い方: bash docs/app-store-assets/source/render.sh
set -eu
cd "$(dirname "$0")"
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
OUT="${OUT:-..}"
Q="${GUIDE:+?guide}"
# 引数: HTML 名 幅 高さ [ページ番号 出力名]
render() {
  local q="${4:+?$4}" name="${5:-$1}"
  "$CHROME" --headless --disable-gpu --hide-scrollbars --allow-file-access-from-files --user-data-dir="$(mktemp -d)" \
    --force-device-scale-factor=1 --window-size="$2,$3" --screenshot="$OUT/$name.png" "file://$PWD/$1.html${q:-$Q}" 2>/dev/null
  # App Store Connect は透明情報つきの画像を受け付けないため、RGB に変換する
  python3 -c "import sys;from PIL import Image;p=sys.argv[1];Image.open(p).convert('RGB').save(p)" "$OUT/$name.png"
}
render header 3840 1646
render search 3840 2560
mkdir -p "$OUT/iphone" "$OUT/ipad"
i=1
for n in shop history note schedule home trust; do
  render screenshots 1320 2868 "$i" "iphone/$i-$n" &
  render screenshots 2064 2752 "$i-ipad" "ipad/$i-$n" &
  i=$((i + 1))
done
wait
