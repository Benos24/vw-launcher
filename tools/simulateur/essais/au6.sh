# clair / sombre quatre fois sur les tuiles et sur la page voiture ; entree et sortie du plein ecran de Performance
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; J=${1:-157}; home; sleep 1
m() { dumpsys gfxinfo $P reset >/dev/null; eval "$2"; sleep 1.3; echo "== $1"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; sleep 1; }
for i in 1 2 3 4; do m tuiles$i "t $J ${2:-44}"; done; input swipe 1000 200 300 200 160; sleep 1.5; for i in 1 2 3 4; do m voiture$i "t $J ${2:-44}"; done; t 899 676; sleep 1.5; for i in 1 2; do m plein$i "t 640 360; sleep .1; t 640 360"; m sort$i "t 640 360; sleep .1; t 640 360"; done; t 899 676; fin
