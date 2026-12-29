# fluidite image par image de chaque mouvement (lu par pg9.py)
. /data/local/tmp/lib.sh; page 1
m() { dumpsys gfxinfo $P reset >/dev/null; t $2 $3; sleep .85; echo "== $1"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; sleep .7; }
for k in 1 2; do m "ouvre Conduite $k" 248 44; m "echange vers Performance $k" 899 676; m "ferme Performance $k" 899 676; m "ouvre Performance $k" 899 676; m "echange vers Conduite $k" 248 44; m "ferme Conduite $k" 248 44; done
