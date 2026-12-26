. /data/local/tmp/lib.sh; logcat -c
# sortie d'une appli plein ecran par la touche Accueil : page voiture, puis tuiles
page $1; sleep 1.5; am start -a android.settings.SETTINGS >/dev/null; sleep 3.2
screenrecord --bit-rate 16000000 --time-limit 4 rk2.mp4 & sleep 1; input keyevent HOME; wait; s fin; fin
