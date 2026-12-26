. /data/local/tmp/lib.sh; logcat -c; G=com.google.android.apps.maps
cp $X /data/local/tmp/ga.xml; U=$(stat -c %u:%g $X); am force-stop $G
sed -i '/name="nav_window"/d; s#</map>#<boolean name="nav_window" value="false" /></map>#' $X; chown $U $X; kill $(pidof $P); sleep 1; am start -n $P/.MainActivity >/dev/null; sleep 5
page 0; s ga1_accueil; t 230 330; sleep 3; s ga2_plein; b --ei boite 65 --es octets "01 21"; sleep .8; s ga3_porte; b --ei boite 65 --es octets "01 20"; sleep 1.5; input keyevent HOME; sleep 1; s ga4_retour; t 1077 676; sleep 1; s ga5_jour; page 1; s ga6_voiture_jour; page 2; s ga7_moniteur_jour; t 640 676; sleep .8; s ga8_menu_jour; input keyevent HOME; sleep 1; page 0; b --ei vol 9; sleep .5; s ga9_volume; sleep 3; t 1077 676; input swipe 230 330 230 330 900; sleep .8; s gab_menu_tuile
input keyevent HOME; sleep 1; cp ga.xml $X; chown $U $X; kill $(pidof $P); fin
