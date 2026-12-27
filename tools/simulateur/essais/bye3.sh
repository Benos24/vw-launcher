# « Au revoir » : apercus, version centree nuit et jour avec porte ouverte, « Aucun », GPS plein ecran
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c
am start -W -n $P/.SettingsActivity >/dev/null; sleep 1.2; t 1036 52; sleep .8; t 1005 153; sleep .8; s bye3_1; t 855 681; sleep 1; s bye3_2; t 1126 681; sleep .8; s bye3_3; t 855 681; sleep .8; t 1090 418; sleep 1.2
input keyevent HOME; sleep 1.5; b --ei boite 65 --es octets "01 00"; sleep .4
acc OFF; sleep .7; s bye3_4; b --ei boite 65 --es octets "01 21"; sleep .6; s bye3_5; acc ON; sleep .5; b --ei boite 65 --es octets "01 00"; sleep 1.5
t 1083 676; sleep 1.5; acc OFF; sleep .7; s bye3_6; acc ON; sleep .5; t 1083 676; sleep 1
regle '<int name="bye" value="2" />' bye; acc OFF; sleep .7; s bye3_7; acc ON
regle '' bye; am start -n com.google.android.apps.maps/com.google.android.maps.MapsActivity --windowingMode 1 >/dev/null 2>&1; sleep 4; b --ei boite 65 --es octets "01 00"; sleep .3; acc OFF; sleep .8; s bye3_8; acc ON; sleep .6; s bye3_9; input keyevent HOME; sleep 1; fin
