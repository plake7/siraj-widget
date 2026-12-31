import os, shutil, re
SRC = 'widget'
APP = 'android/app/src/main'
JAVA = os.path.join(APP, 'java', 'com', 'siraj', 'app')
os.makedirs(JAVA, exist_ok=True)
for f in os.listdir(os.path.join(SRC, 'java')):
    shutil.copy(os.path.join(SRC, 'java', f), JAVA)
for sub in ('layout', 'xml', 'values', 'raw'):
    dst = os.path.join(APP, 'res', sub)
    os.makedirs(dst, exist_ok=True)
    for f in os.listdir(os.path.join(SRC, 'res', sub)):
        shutil.copy(os.path.join(SRC, 'res', sub, f), dst)
mf = os.path.join(APP, 'AndroidManifest.xml')
s = open(mf, encoding='utf-8').read()
if 'PrayerWidget' not in s:
    rec = open(os.path.join(SRC, 'receiver.xml'), encoding='utf-8').read()
    s = s.replace('</application>', rec + '\n    </application>', 1)
    open(mf, 'w', encoding='utf-8').write(s)
s = open(mf, encoding='utf-8').read()
if 'RECEIVE_BOOT_COMPLETED' not in s:
    perms = open(os.path.join(SRC, 'perms.xml'), encoding='utf-8').read()
    s = s.replace('<application', perms + '\n    <application', 1)
    open(mf, 'w', encoding='utf-8').write(s)
print('widget files added')
