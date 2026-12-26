. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }
home; f 65 "01 20"; f 65 "01 21"; f 33 "45 74 05 0a 02"; sleep .7; s cq1_porte; rev 1; sleep .7; rev 0; sleep .8; s cq2_apres_recul
f 34 "05 04 00 00"; sleep .7; s cq3_radar; t 300 300; sleep .7; s cq4_porte_encore; t 300 300; sleep .7; s cq5_rien; f 65 "01 20"; sleep 1.5
f 33 "45 74 06 0a 02"; sleep .5; f 34 "05 04 01 00"; sleep .6; t 300 300; sleep .7; s cq6_rien; fin
