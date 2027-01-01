# toutes premieres ouvertures apres une installation : images de chacune, lues par au1.py
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 57 --ei etat 32 --ei rythme 600 --ez gros true; sleep 2
m() { dumpsys gfxinfo $P reset >/dev/null; eval "$2"; sleep ${3:-1}; echo "== $1"; dumpsys gfxinfo $P framestats | grep -E '^Flags|^[0-9]+,'; sleep .7; }
m conduite "t 248 44"; sleep 1; m etat "t 110 224" 1.6; sleep 1.5; m infos "t 110 308" 1.6; m ferme "t 248 44"; m perf "t 899 676"; m perf_ferme "t 899 676"; m menu "t 640 676"; m menu_ferme "t 640 676"; m voiture "input swipe 1000 200 300 200 160"; m porte "b --ei message 1285 --es octets 40" 1.6; b --ei message 1285 --es octets 00; fin
