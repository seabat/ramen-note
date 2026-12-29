"""アプリアイコンの外側の背景だけを透明にして、ノートの絵 notebook.png を作る。"""
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter

here = Path(__file__).resolve().parent
icon = here.parents[2] / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/ic_app_icon.png"
im = Image.open(icon).convert("RGB")
# 四隅から塗りつぶし、ノートの黒い縁で止まった範囲を「外側」とする
key = (255, 0, 255)
work = im.copy()
for p in [(0, 0), (1023, 0), (0, 1023), (1023, 1023)]:
    ImageDraw.floodfill(work, p, key, thresh=60)
diff = ImageChops.difference(work, Image.new("RGB", im.size, key)).convert("L")
mask = diff.point(lambda v: 255 if v else 0)
# 縁に残る背景色を1px削り、なめらかにする
mask = mask.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.8))
im.putalpha(mask)
box = mask.point(lambda v: 255 if v > 40 else 0).getbbox()
im.crop(box).save(here / "notebook.png")
print(box)
