. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }; app() { am start -a android.intent.action.SHOW_ALARMS >/dev/null; sleep 1.8; }
home; f 65 "01 20"; f 33 "45 74 05 0a 02"; sleep .8; s ap01_clim_accueil; app; s ap02_clim_passe_appli; input keyevent HOME; sleep 1.2; s ap03_clim_revient; sleep 6
app; f 33 "45 74 06 0a 02"; sleep .8; s ap04_clim_appli; t 640 300; sleep .6; s ap05_touche
f 34 "05 04 01 03"; sleep .8; s ap06_radar_appli; sleep 3; f 65 "01 21"; sleep .8; s ap07_porte_appli; b --ei vol 14; sleep .6; s ap08_porte_volume
input keyevent HOME; sleep 1.5; s ap09_porte_accueil; rev 1; sleep .6; rev 0; sleep .8; app; s ap10_porte_appli; f 65 "01 20"; sleep .5; s ap11_fermee; sleep 1.5; s ap12_rien; input keyevent HOME; sleep 1
echo "fenetres $(dumpsys window windows | grep -c 'Window #.*VW Launcher')"; fin
