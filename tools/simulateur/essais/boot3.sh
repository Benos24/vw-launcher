# « Installer l'animation » : etapes affichees, video copiee a la racine, ancien zip retire, AUCUNE commande systeme ; logo inchange
. /data/local/tmp/lib.sh; logcat -c
devant() { dumpsys activity activities 2>/dev/null | grep -m1 topResumed | grep -q "$1" || echo "ATTENTION : $1 pas devant"; }
appops set $P MANAGE_EXTERNAL_STORAGE allow; rm -f /sdcard/vw-cercle.mp4; mkdir -p /sdcard/logo; echo x > /sdcard/bootanimation-cercle.zip; echo x > /sdcard/logo/logo-vw-centre.png; echo x > /sdcard/logo/autre.png
am start -W -n $P/.SettingsActivity >/dev/null; sleep 2.5; devant SettingsActivity; t 125 584; sleep .8; t 1188 51; sleep .8; t 400 490; sleep 1.2; s bt1
t 600 400; sleep 1; s bt2
B=$(uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; sed 's/<node/\n<node/g' u.xml | grep 'text="Ouvrir"' | grep -oE '\[[0-9]+,[0-9]+\]' | tr -d '[]' | tr '\n' ',' | awk -F, '{print int(($1+$3)/2), int(($2+$4)/2)}'); echo "bouton $B"
t $B; sleep 3; s bt3; dumpsys activity activities | grep -m1 topResumed; echo "commandes : $(logcat -d -s FAUXTW | grep -c commande)"; ls -la /sdcard/*.zip /sdcard/*.mp4 2>&1; md5sum /sdcard/vw-cercle.mp4
t 600 285; sleep 2; s bt4; ls /sdcard/logo; input keyevent BACK; sleep .5; rm -r /sdcard/logo /sdcard/vw-cercle.mp4; input keyevent HOME; fin
