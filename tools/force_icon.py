import glob, os
from PIL import Image, ImageDraw
src = Image.open('assets/icon-only.png').convert('RGBA')
res = 'android/app/src/main/res'
sizes = {'mdpi':48,'hdpi':72,'xhdpi':96,'xxhdpi':144,'xxxhdpi':192}
for d, n in sizes.items():
    folder = res + '/mipmap-' + d
    os.makedirs(folder, exist_ok=True)
    im = src.resize((n, n), Image.LANCZOS)
    im.save(folder + '/ic_launcher.png')
    im.save(folder + '/ic_launcher_foreground.png')
    mask = Image.new('L', (n*4, n*4), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, n*4-1, n*4-1), fill=255)
    mask = mask.resize((n, n), Image.LANCZOS)
    r = im.copy()
    r.putalpha(mask)
    r.save(folder + '/ic_launcher_round.png')
for f in glob.glob(res + '/mipmap-anydpi*/*.xml'):
    os.remove(f)
print('icons forced')
