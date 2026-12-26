# page Performance ouverte : climatisation, radar, porte, volume, recul, contact ; elle doit rester dessous et revenir intacte
. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; f 65 "01 20"; b --ei rouler 1 --ei rythme 600 --ez gros true
page 1; t 899 676; sleep 1.5; f 33 "45 74 05 0a 02"; sleep .8; s qd01_clim; t 640 300; sleep .8; s qd02_touche
f 34 "05 04 01 03"; sleep .8; s qd03_radar; sleep 3.4; f 65 "01 21"; sleep .8; s qd04_porte; t 1092 676; sleep 1; s qd05_porte_jour; f 65 "01 20"; sleep 1.8; s qd06_jour
b --ei vol 17; sleep .7; s qd07_volume; sleep 3; rev 1; sleep .8; s qd08_recul; rev 0; sleep 1; s qd09_apres; t 1092 676; sleep .8
f 33 "45 74 06 0a 02"; sleep .5; t 899 676; sleep 1; s qd10_ferme; sleep 1; acc OFF; sleep 1; acc ON; sleep 1.5; s qd11_contact; b --ei rouler 0; fin
