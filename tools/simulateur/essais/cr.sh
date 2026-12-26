. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; n() { dumpsys window windows | grep -c "Window #.*VW Launcher"; }
home; N0=$(n); b --ei rouler 1 --ei etat 33 --ei rythme 600 --ez gros true
f 65 "01 21"; f 33 "45 74 05 0a 02"; sleep .4; rev 1; sleep .7; s cr1_recul; rev 0; sleep .8; s cr2_retour_porte
f 65 "01 20"; sleep 1.4; s cr3_clim_apres; sleep 1
f 34 "05 04 00 00"; sleep .3; t 1092 676; sleep .8; s cr4_radar_journuit; sleep 3
f 65 "01 30"; sleep .5; acc OFF; sleep 1; acc ON; sleep .6; s cr5_contact; f 65 "01 20"; sleep 9; home
am start -a android.intent.action.SHOW_ALARMS >/dev/null; sleep 2; f 65 "01 22"; b --ei vol 13; sleep .7; s cr6_appli_porte_volume; input keyevent HOME; sleep 1.5; s cr7_accueil_porte
f 65 "01 20"; sleep 1.3; f 35 "00 01 02 00"; sleep .5; input keyevent HOME; sleep .6; s cr8_radar_accueil; sleep 4; b --ei rouler 0; s cr9_fin; echo "fenetres $N0 -> $(n)"; fin
