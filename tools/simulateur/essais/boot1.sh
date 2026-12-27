. /data/local/tmp/lib.sh
# page provisoire « Logo et animation » : sans autorisation, puis avec ; copie exacte ; effacement de nos seules copies
devant() { dumpsys activity activities 2>/dev/null | grep -m1 topResumed | grep -q "$1" || { echo "ARRET : $1 pas devant"; exit; }; }
input keyevent HOME; appops set $P MANAGE_EXTERNAL_STORAGE default; rm -rf /sdcard/logo /sdcard/bootanimation-cercle.zip; sleep 5   # retirer ce droit redemarre le launcher
mkdir -p /sdcard/logo; echo x > /sdcard/logo/autre.png
am start -W -n $P/.SettingsActivity >/dev/null; sleep 2.5; devant SettingsActivity; t 125 584; sleep .8; t 1188 51; sleep .8; s bo1
t 400 470; sleep 1.2; s bo2
t 600 285; sleep 2; devant Manage; s bo3
appops set $P MANAGE_EXTERNAL_STORAGE allow; input keyevent BACK; sleep 1.5; devant SettingsActivity
t 600 285; sleep 2; echo "logos:"; ls -la /sdcard/logo
t 600 400; sleep 3; ls -la /sdcard/*.zip /sdcard/.boot* 2>&1; md5sum /sdcard/bootanimation-cercle.zip /sdcard/logo/logo-vw.png; s bo4
t 600 516; sleep 1.2; echo "apres effacement:"; ls -A /sdcard/logo /sdcard/*.zip 2>&1; s bo5
input keyevent BACK; sleep .8; s bo6; rm -r /sdcard/logo; fin
