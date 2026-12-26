. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }
home; t 1092 676; sleep 1.2; f 65 "01 20"; t 300 350; sleep 2.5; f 65 "01 21"; sleep .8; s aq1_carte_touchee; f 65 "01 20"; sleep 1.5; input keyevent HOME; sleep 1
am start -n $P/.SettingsActivity >/dev/null; sleep 1.5; f 33 "45 74 05 0a 02"; sleep .8; s aq2_reglages_clim; f 34 "05 04 01 03"; sleep .8; s aq3_reglages_radar; sleep 3.2
am start -a android.intent.action.SHOW_ALARMS >/dev/null; sleep 1.5; f 33 "45 74 04 0a 02"; sleep .7; s aq4_jour_clim; f 65 "01 28"; sleep .8; s aq5_jour_porte; f 65 "01 20"; sleep 1.5; input keyevent HOME; sleep 1.2
t 1200 44; sleep 1; f 33 "45 74 03 0a 02"; sleep .7; s aq6_menu_clim; t 640 300; sleep .6; input keyevent HOME; sleep 1
f 65 "01 21"; kill $(pidof $P); sleep 1; input keyevent HOME; b --ei rouler 1 --ei etat 33 --ei rythme 600; for i in 1 2 3 4; do sleep 1.2; s aq7_dem$i; done; sleep 3; b --ei rouler 1 --ei etat 33 --ei rythme 600; sleep 1.5; s aq8_porte; b --ei rouler 0; f 65 "01 20"; fin
