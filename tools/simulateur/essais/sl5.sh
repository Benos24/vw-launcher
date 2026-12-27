# photos finales, relief de nuit, puis reglages remis comme avant
. /data/local/tmp/lib.sh; . ./reglage.sh; logcat -c
etat() { t 248 44; sleep 1.2; input swipe 900 300 300 300 160; sleep 1.2; }
f() { b --ei boite 65 --es octets "02 03 20 00 00 05 82 00 64 $1 2A"; b --ei boite 65 --es octets "01 20"; sleep .7; }
regle '    <int name="mon_tile" value="1" />' mon_tile; etat; f "02 65 5F"; s sl5_1
regle '    <int name="mon_tile" value="3" />' mon_tile; etat; f "02 5B 8C"; s sl5_2; f "02 65 5F"; s sl5_3
regle '' service; etat; s sl5_4; grep -c -a '"service"' $X; grep -a 'mon_tile\|accent' $X
fin
