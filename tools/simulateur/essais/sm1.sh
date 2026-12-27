# nouvel ordre des tuiles d'Etat, appui long en haut a gauche et nulle part ailleurs
. /data/local/tmp/lib.sh; logcat -c
input keyevent HOME; sleep 1.5; t 248 44; sleep 1.2; input swipe 900 300 300 300 160; sleep 1.2
b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 02 2C 2C 2A"; b --ei boite 65 --es octets "01 20"; sleep .8; s sm1_1
input swipe 124 555 124 555 800; sleep 1; s sm1_2
input swipe 124 215 124 215 800; sleep 1.3; s sm1_3; t 401 327; sleep 1
t 1083 676; sleep 1.5; s sm1_4; t 1083 676; sleep 1; fin
