# suite de sl1 : enregistrer, decompte, jaune, rouge, moteur coupe, jour
. /data/local/tmp/lib.sh; logcat -c
f() { b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 $1 2A"; sleep .7; }
input keyevent HOME; sleep 1.5; t 248 44; sleep 1.2; input swipe 900 300 300 300 160; sleep 1.2
f "02 2C 2C"; input swipe 124 555 124 555 800; sleep 1.3; input text 5430; sleep .4; t 879 327; sleep 1; s sl2_1
f "02 2C 2D"; s sl2_2          # 5429
f "02 35 AA"; s sl2_3          # +2430 = 3000 jaune
f "02 3D 7B"; s sl2_4          # +4431 = 999 rouge
t 1083 676; sleep 1.5; s sl2_5; grep -a '"service"' $X
f "02 35 AA"; s sl2_6          # jaune de jour
fin
