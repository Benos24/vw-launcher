# ouverture de Conduite par le bouton voiture, quatre fois, en roulant puis à l'arrêt : retards image par image (lu par pg9.py), à filmer depuis le PC (adb emu screenrecord). ov1.sh 57
. /data/local/tmp/lib.sh; input keyevent HOME; sleep 1; b --ei rouler ${1:-57} --ei etat 32 --ei rythme 600 --ez gros true; b --ei message 1285 --es octets "00"; page 1; sleep 3
for k in 1 2 3 4; do dumpsys gfxinfo $P reset >/dev/null; t 248 44; sleep 1.9; echo "== ouvre $k"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; sleep .8; t 248 44; sleep 1.6; done; fin
