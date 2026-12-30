import math, os
from PIL import Image, ImageDraw, ImageFilter
import numpy as np
S = 2048
yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) / S
top = np.array([46, 28, 120], np.float32); bot = np.array([7, 10, 31], np.float32)
t = np.clip(yy * 1.05, 0, 1)[..., None]
bg = top * (1 - t) + bot * t
d = np.sqrt((xx - .5) ** 2 + (yy - .56) ** 2)
glow = np.clip(1 - d / .55, 0, 1)[..., None] ** 2
bg = bg + glow * np.array([255, 190, 90], np.float32) * .55
img = Image.fromarray(np.clip(bg, 0, 255).astype(np.uint8)).convert("RGBA")
def layer(): return Image.new("RGBA", (S, S), (0, 0, 0, 0))
fx, fy = S * .5, S * .5
halo = layer(); hd = ImageDraw.Draw(halo)
hd.ellipse([fx - 520, fy - 520, fx + 520, fy + 520], fill=(255, 200, 100, 120))
halo = halo.filter(ImageFilter.GaussianBlur(150)); img = Image.alpha_composite(img, halo)
lamp = layer(); ld = ImageDraw.Draw(lamp)
ld.pieslice([fx - 330, fy + 130, fx + 330, fy + 560], 0, 180, fill=(255, 205, 110, 255))
ld.rounded_rectangle([fx - 360, fy + 110, fx + 360, fy + 170], 28, fill=(255, 225, 150, 255))
ld.ellipse([fx + 270, fy + 190, fx + 470, fy + 290], fill=(255, 205, 110, 255))
ld.polygon([(fx + 300, fy + 200), (fx + 470, fy + 200), (fx + 400, fy + 250)], fill=(255, 205, 110, 255))
ld.rounded_rectangle([fx - 90, fy + 540, fx + 90, fy + 610], 20, fill=(240, 180, 80, 255))
ld.rounded_rectangle([fx - 190, fy + 590, fx + 190, fy + 650], 26, fill=(255, 205, 110, 255))
sh = layer(); sd = ImageDraw.Draw(sh)
sd.pieslice([fx - 250, fy + 150, fx + 150, fy + 500], 20, 130, fill=(255, 255, 255, 70))
lamp = Image.alpha_composite(lamp, sh)
img = Image.alpha_composite(img, lamp)
def teardrop(cx, base, h, w, col):
    L = layer(); D = ImageDraw.Draw(L); pts = []
    for i in range(0, 201):
        v = i / 200
        half = w * math.sin(math.pi * v ** 0.75)
        pts.append((cx + half + (1 - v) ** 2 * w * .25, base - v * h))
    for i in range(200, -1, -1):
        v = i / 200
        half = w * math.sin(math.pi * v ** 0.75)
        pts.append((cx - half + (1 - v) ** 2 * w * .25, base - v * h))
    D.polygon(pts, fill=col); return L
for L in (teardrop(fx, fy + 125, 520, 150, (255, 140, 40, 255)),
          teardrop(fx + 6, fy + 120, 400, 105, (255, 205, 80, 255)),
          teardrop(fx + 8, fy + 115, 270, 60, (255, 247, 215, 255))):
    img = Image.alpha_composite(img, L)
cx, cy, r = S * .80, S * .2, 120
mask = Image.new("L", (S, S), 0); md = ImageDraw.Draw(mask)
md.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
md.ellipse([cx - r + 60, cy - r - 25, cx + r + 60, cy + r - 25], fill=0)
cres = layer(); cres.paste(Image.new("RGBA", (S, S), (235, 240, 255, 255)), (0, 0), mask)
img = Image.alpha_composite(img, cres)
st = layer(); sd = ImageDraw.Draw(st)
for (x, y, s_) in [(.2, .2, 26), (.32, .12, 16), (.14, .42, 14), (.86, .5, 16), (.68, .1, 12)]:
    X, Y = x * S, y * S
    sd.polygon([(X, Y - s_ * 2), (X + s_ * .5, Y - s_ * .5), (X + s_ * 2, Y), (X + s_ * .5, Y + s_ * .5), (X, Y + s_ * 2), (X - s_ * .5, Y + s_ * .5), (X - s_ * 2, Y), (X - s_ * .5, Y - s_ * .5)], fill=(255, 235, 170, 235))
img = Image.alpha_composite(img, st)
os.makedirs("assets", exist_ok=True)
img.convert("RGB").resize((1024, 1024), Image.LANCZOS).save("assets/icon-only.png")
