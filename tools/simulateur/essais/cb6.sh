# apercu de la clim dans Reglages, puis clim en sombre ; remet le mode clair
. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 5; set1; t 130 133; sleep 1; t 500 505; sleep 2; s ec_1; input keyevent BACK; sleep .6; input keyevent BACK; sleep 1; input keyevent HOME; sleep 1.5
t 157 44; sleep 2; b --ei message 1289 --es octets "40 94 0B 13 00 00"; sleep 2; s ec_2; t 640 300; sleep 1.2; s ec_3; t 157 44; sleep 2; grep -o 'name="day" value="[a-z]*"' $X; fin
