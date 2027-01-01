# portes, radar et clim dans le mode en cours, plein ecran. mc3.sh p | r | c | d
. /data/local/tmp/lib.sh; logcat -c; air() { b --ei message 1289 --es octets "$1"; }; porte() { b --ei message 1285 --es octets "$1"; }; radar() { b --ei message 1287 --es octets "$1"; }
input keyevent HOME; sleep 1; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; sleep 1
case $1 in
p) porte "00"; sleep 1; porte "40"; sleep 2.2; s p1; porte "C8"; sleep 2.2; s p2; porte "00"; sleep 1.2; s p3; sleep 2;;
r) R="FF 20 40 FF 64 FF FF FF FF 64"; radar "$R"; sleep .8; radar "$R"; sleep .5; s r1; R="FF 20 40 FF 20 40 60 70 FF 64"; radar "$R"; sleep .8; radar "$R"; sleep .9; s r2; radar "FF FF FF FF 64 FF FF FF FF 64"; sleep 1; s r3; sleep 3;;
c) air "00 10 11 13 00 00"; sleep 5; air "40 54 11 13 00 00"; sleep 3; s c1; sleep 2; air "40 34 0B 19 00 00"; sleep 1.9; s c2; sleep 4.5; air "40 94 0B 19 00 00"; sleep 1.9; s c3; sleep 3;;
d) air "40 54 0B 19 00 00"; sleep 7; air "40 54 0B 19 80 00"; sleep 1.7; s d1; sleep 6; air "40 54 0B 19 00 00"; sleep 1; air "40 54 0B 19 40 00"; sleep 3.6; s d2; sleep 6; air "40 54 0B 19 00 30"; sleep 3; s d3; sleep 4;;
esac
logcat -d | grep -E "FATAL|AndroidRuntime|W VW" | head -5; fin
