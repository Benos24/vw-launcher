# Juge le film et les relevés de verif.sh, puis fait la planche.
import sys, glob, cv2, numpy as np
o = sys.argv[1]; c = cv2.VideoCapture(o + '/vf.mp4'); n = 0; bad = []; t0 = t = None
while True:
    ok, f = c.read()
    if not ok: break
    t = c.get(0); t0 = t if t0 is None else t0; n += 1
    z = f[88:205, 280:1000].astype(int)   # faux panneau de volume, peint en violet
    if ((z[..., 0] - z[..., 1] > 45) & (z[..., 2] - z[..., 1] > 45) & (abs(z[..., 0] - z[..., 2]) < 40)).sum() > 120: bad.append(round(t / 1000, 1))
r = dict(l.split() for l in open(o + '/r.txt') if len(l.split()) == 2)
s = n / max(1, (t - t0) / 1000) if n > 1 else 0
def dit(nom, bon, val): print('OK    ' if bon else 'DEFAUT', nom, ':', val)
dit("panneau d'origine visible", n and not bad, f'{len(bad)} images {bad[:5]}')
print('OK    ' if s >= 40 else 'DOUTE ', f'fluidité : {s:.0f} images/s', '' if s >= 40 else '-> fermer et rouvrir le simulateur, puis recommencer')
dit('plantage ou blocage', r.get('erreurs') == '0', r.get('erreurs'))
dit('images dessinées au repos (4 s)', int(r.get('repos', 999)) <= 8, r.get('repos'))
dit('fenêtres (6 ou 7)', r.get('fenetres') in ('6', '7'), r.get('fenetres'))
dit('mémoire (moins de 120 Mo)', int(r.get('memoire', 999999)) < 120000, r.get('memoire'))
i = [cv2.resize(cv2.imread(x), (640, 360)) for x in sorted(glob.glob(o + '/vf_*.png'))]
while len(i) % 2: i.append(np.zeros((360, 640, 3), np.uint8))
cv2.imwrite(o + '/planche.png', np.vstack([np.hstack(i[k:k + 2]) for k in range(0, len(i), 2)]))
print('planche :', o + '/planche.png')
