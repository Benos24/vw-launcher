. /data/local/tmp/lib.sh; logcat -c; G=com.google.android.apps.maps
plein() { t 1200 44; sleep 1; t 560 212; sleep 1.6; }
H() { input keyevent HOME; }
home; sleep 5; plein; H; sleep 1.1; rev 1; sleep .7; s g1_1_recul_pendant; rev 0; sleep 2.5; s g1_2_apres
home; sleep 4
plein; H; sleep .9; b --ei vol 15; sleep .5; s g1_3_volume_pendant; sleep 3; s g1_4_apres
plein; H; sleep .9; t 230 580; am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 2; s g1_5_appli_pendant; H; sleep 3; s g1_6_retour
plein; H; sleep .7; t 1003 676; sleep 2.5; s g1_7_page_pendant; page 0; sleep 1
fin
