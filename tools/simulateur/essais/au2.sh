# Performance plein ecran : entre et sort 3 fois, photo apres chaque double appui ; images longues a chaque fois
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; home; t 899 676; sleep 1.5; n=0
m() { dumpsys gfxinfo $P reset >/dev/null; t 640 360; sleep .12; t 640 360; sleep 1.1; echo "== $1$2"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; n=$((n+1)); s ed_$n; sleep .6; }
for k in 1 2 3; do m entre $k; m sort $k; done; t 899 676; fin
