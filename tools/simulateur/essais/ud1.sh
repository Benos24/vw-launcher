# toutes les pages et fenetres avec une couleur : $1 fond, $2 couleur, $3 jour, $4 nom
. /data/local/tmp/lib.sh; logcat -c; for k in AIR_POPUP_WINDOW SYSTEM_DOOR2 SYSTEM_FRONT_FRADAR; do settings put system $k 0; done
input keyevent HOME; sleep 1; kill -STOP $(pidof $P)
grep -vE 'name="(day|accent|ground|bg_black)"' $X | sed "s#</map>#    <boolean name=\"day\" value=\"$3\" />\n    <int name=\"accent\" value=\"$2\" />\n    <int name=\"ground\" value=\"$1\" />\n</map>#" > x.xml; cat x.xml > $X
kill -9 $(pidof $P); sleep 1; input keyevent HOME; sleep 7; b --ei rouler 2 --ei etat 32 --ei rythme 600 --ez gros true; page 0; s ud_01tuiles
t 1123 44; sleep 1.2; s ud_02voiture; t 1123 44; sleep 1.5; s ud_03moniteur; t 1123 44; sleep 1.2
t 906 676; sleep 1.8; s ud_04perf; input swipe 900 300 300 300 160; sleep 1; s ud_05offroad; t 906 676; sleep 1
t 64 44; sleep 1; s ud_06menu; input keyevent HOME; sleep 1.2
b --ei message 1285 --es octets "A8"; sleep 1.4; s ud_07portes; b --ei message 1285 --es octets "00"; sleep 2.6
b --ei message 1289 --es octets "44 74 0F 0F 00 00"; sleep .4; b --ei message 1289 --es octets "44 75 0F 11 00 21"; sleep 1.4; s ud_08clim; t 640 40; sleep 5
b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; sleep 1.2; s ud_09radar; sleep 3.5
b --ei vol 14; sleep .6; s ud_10volume; sleep 2.6
set1; s ud_11reglages; b --ei rouler 0; input keyevent HOME; fin
