# limites 3000 et 999, depasse, vidange faite, relance
. /data/local/tmp/lib.sh; logcat -c
f() { b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 $1 2A"; sleep .7; }
f "02 35 AB"; s sl3_1          # 3000 jaune, jour
f "02 3D 7C"; s sl3_2          # 999 rouge, jour
t 1083 676; sleep 1.5; s sl3_3 # 999 rouge, nuit
f "02 41 FF"; s sl3_4          # depasse : 0 km
input swipe 124 555 124 555 800; sleep 1.3; s sl3_5; t 640 327; sleep 1; s sl3_6
fin
