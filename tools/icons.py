# Converts Material Symbols (Apache 2.0) SVGs into Android vector drawables.
import re, sys, os
SRC = '/tmp/ms/package/rounded/'
OUT = sys.argv[1]
NAMES = sys.argv[2].split(',')
for n in NAMES:
    for fill in (False, True):
        f = SRC + n + ('-fill' if fill else '') + '.svg'
        if not os.path.exists(f):
            continue
        d = re.search(r'<path d="([^"]+)"', open(f).read()).group(1)
        name = 'ms_' + n.replace('-', '_') + ('_f' if fill else '')
        if name[3].isdigit(): name = 'ms_n' + name[3:]
        open(os.path.join(OUT, name + '.xml'), 'w').write(
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" '
            'android:viewportWidth="960" android:viewportHeight="960"><group android:translateY="960">'
            f'<path android:fillColor="#FFFFFFFF" android:pathData="{d}"/></group></vector>')
print('ok')
