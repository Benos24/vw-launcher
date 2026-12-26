. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }
G=com.google.android.apps.maps
w() { echo "$1 : $(dumpsys activity activities | grep -E "^ *\* Task\{.*$G" | head -1 | grep -oE "mode=[a-z]+|visible=[a-z]+" | tr '\n' ' ') $(dumpsys activity activities | grep -A6 -E "\* Task\{.*$G" | grep -oE "mBounds=Rect\([^)]*\)" | head -1) devant $(dumpsys activity activities | grep -m1 topResumedActivity | grep -oE "ma.passat.mib/[.A-Za-z]*|apps.maps")"; }
menu() { t 1200 44; sleep 1; t 560 212; }
home; sleep 1; w tuile; f 65 "01 20"
menu; sleep 1.2; s gp01_plein; w plein; f 33 "45 74 05 0a 02"; sleep .7; s gp02_clim; t 640 300; f 65 "01 21"; sleep .7; s gp03_porte; f 65 "01 20"; sleep 1.4; b --ei vol 12; sleep .6; s gp04_volume; sleep 2.5
input keyevent HOME; sleep .5; s gp05_retour05; sleep 1.5; s gp06_retour2; w retour
for i in 1 2 3; do menu; sleep .8; input keyevent HOME; sleep 1; done; sleep 2.5; s gp07_rapide; w rapide
menu; sleep 1.2; rev 1; sleep .8; s gp08_recul; rev 0; sleep 1; s gp09_apres_recul; w recul; acc OFF; sleep 1; acc ON; sleep 2; s gp10_contact; w contact; input keyevent HOME; sleep 2.5; w retour2
fin
