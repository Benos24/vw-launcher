# une ouverture puis une fermeture, image par image
. /data/local/tmp/lib.sh; page 1; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1
for k in ouvre ferme; do dumpsys gfxinfo $P reset >/dev/null; t 899 676; sleep .75; echo "== $k"; dumpsys gfxinfo $P framestats | grep -E '^Window|^[0-9]+,'; done
