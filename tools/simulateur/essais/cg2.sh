# duree de la clim en 3D (reglage 2 s du poste, comme dans la voiture), puis ouverture de ZLINK depuis Conduite et depuis les tuiles, filmees. cg2.sh nom
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; vue() { dumpsys SurfaceFlinger 2>/dev/null | grep -c "SurfaceView\|TextureView" >/dev/null; }
logcat -c; settings put system AIR_POPUP_WINDOW 4; home; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1; t 247 44; sleep 2; air "40 54 15 15 00 00"; sleep 7
command screenrecord --time-limit 30 --bit-rate 12000000 $PWD/cg2.mp4 & R=$!; sleep 1.5
air "40 94 15 15 00 00"; sleep 8
Z=$(pm list packages | grep -oE "com.zjinnova.zlink|com.google.android.deskclock" | tail -1); echo "appli $Z"
for i in 1 2; do monkey -p $Z -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 2.5; input keyevent HOME; sleep 2.5; [ $i = 1 ] && t 247 44; sleep 1.5; done
wait $R; settings delete system AIR_POPUP_WINDOW >/dev/null; home; s cg2_fin; fin
