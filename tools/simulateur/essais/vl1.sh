# volant en gros plan (température changée) avec l'air : froid, chaud, ventilation forte ; captures exactes
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; input keyevent HOME; sleep 1; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; air "40 54 11 13 00 00"; sleep 7
air "40 54 0B 13 00 00"; sleep 2.6; s v_froid; sleep 4.5; air "40 57 1F 13 00 00"; sleep 2.6; s v_chaud; sleep 4.5; air "40 57 07 13 00 00"; sleep 1; s v_va; sleep 1.6; s v_fort; sleep 5; fin
