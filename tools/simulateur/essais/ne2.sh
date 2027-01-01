# netteté de la clim : captures exactes, et images en retard
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; input keyevent HOME; sleep 1; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; air "00 10 11 13 00 00"; sleep 4
air "40 54 11 13 00 00"; sleep 5.5; s n_milieu; dumpsys gfxinfo ma.passat.mib reset >/dev/null; air "40 54 0B 13 00 00"; sleep 2.5; s n_volant; sleep 3; air "40 34 0B 13 00 00"; sleep 2.6; s n_pieds; sleep 3; air "40 34 0B 13 80 00"; sleep 3; s n_vitre; sleep 3; air "40 34 0B 13 00 00"; sleep 1; air "40 34 0B 13 00 30"; sleep 2.6; s n_siege; sleep 3.5
dumpsys gfxinfo ma.passat.mib | grep -E "Total frames|Janky frames:|50th|99th" | head -4; fin
