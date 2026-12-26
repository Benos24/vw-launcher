. /data/local/tmp/lib.sh; logcat -c; G=com.google.android.apps.maps
plein() { t 1200 44; sleep 1; t 560 212; sleep 1.6; }
H() { input keyevent HOME; }
home; sleep 5; plein; H; sleep 1.1; rev 1; sleep .7; s g2_01_recul_pendant; rev 0; sleep 2.5; s g2_02_apres
home; sleep 4
plein; H; sleep .9; t 1077 676; sleep 2.6; s g2_08_jour_pendant; t 1077 676; sleep 1
plein; am force-stop $G; sleep 2; s g2_09_maps_ferme; sleep 6; s g2_10_rouvert
plein; plein; H; sleep .4; H; sleep .4; H; sleep 3; s g2_11_accueil_x3; t 640 676; sleep .8; s g2_12_menu; fin
