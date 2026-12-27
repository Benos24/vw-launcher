# « Au revoir » : le choix dans les Reglages (3 apercus), CarPlay present, marche arriere, contact coupe deux fois, version centree
. /data/local/tmp/lib.sh; logcat -c
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1.2; t 1036 52; sleep 1; t 1005 153; sleep 1; s bye2_1
input keyevent HOME; sleep 1.2
am broadcast -a com.zjinnova.zlink --es status CONNECTED --es phoneMode carplay_wired >/dev/null; b --ei boite 65 --es octets "01 00"; sleep .5
acc OFF; sleep .5; acc OFF; sleep .8; s bye2_2
rev 1; sleep 1.6; s bye2_3; rev 0; sleep 1.5; s bye2_4; acc ON; sleep 1
am broadcast -a com.zjinnova.zlink --es status DISCONNECT >/dev/null
fin; grep -o -e 'name="bye[^/]*' $X
