# service « VW Launcher » coupé : page Performance, gestes, fenêtres, menu, recul ; puis remis pendant qu'elle est ouverte
. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; f 65 "01 20"; page 1; settings put secure enabled_accessibility_services ''; sleep 5; b --ei rouler 1 --ei rythme 600 --ez gros true
t 899 676; sleep 1.3; s qg1_a; input swipe 640 420 640 250 200; sleep 1.2; s qg1_b; input swipe 900 330 300 330 200; sleep 1.2; s qg1_c; t 1092 676; sleep 1; s qg1_d; t 1092 676; sleep .7
f 65 "01 21"; sleep 1; s qg1_e; f 65 "01 20"; sleep 1.8; t 640 676; sleep 1; s qg1_f; t 640 676; sleep .8; rev 1; sleep .8; s qg1_g; rev 0; sleep 1.2; s qg1_h
settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 3; s qg1_i; t 899 676; sleep 1; s qg1_j; b --ei rouler 0; page 0; s qg1_k; t 899 676; sleep .8; input swipe 640 330 640 460 200; sleep .8; t 899 676; fin
