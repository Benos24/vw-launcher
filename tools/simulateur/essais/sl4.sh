# remise a 10000, memoire apres relance, balayage depuis la tuile, trois autres styles
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c
f() { b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 $1 2A"; sleep .7; }
etat() { t 248 44; sleep 1.2; input swipe 900 300 300 300 160; sleep 1.2; }
t 830 460; sleep 1; s sl4_1; f "02 41 FF"; f "02 42 00"; s sl4_2; grep -a '"service"' $X
input tap 124 555; sleep .5; input swipe 124 555 700 555 160; sleep 1.2; s sl4_3
f "02 65 5F"
for v in 0 1 2; do regle "    <int name=\"mon_tile\" value=\"$v\" />" mon_tile; etat; s sl4_$((v+4)); [ $v = 1 ] && { t 1083 676; sleep 1.5; s sl4_7; t 1083 676; sleep 1; }; done
regle '    <int name="mon_tile" value="3" />' mon_tile; grep -a '"service"' $X
fin
