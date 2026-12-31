# images dessinees et memoire du launcher pendant qu'une autre appli est devant (doit etre 0), depuis tuiles puis page voiture
. /data/local/tmp/lib.sh; b --ei rouler 2 --ei etat 0 --ei rythme 600 --ez gros true; sleep 2
for p in 0 1; do page $p; sleep 1; am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 3.5; dumpsys gfxinfo $P reset >/dev/null; sleep 5
echo "page $p, autre appli devant 5 s : $(dumpsys gfxinfo $P | grep 'Total frames' | tr -d '\n') ; $(dumpsys meminfo $P | grep -E 'TOTAL PSS|Graphics:|EGL|GL mtrack' | tr -s ' ' | tr '\n' ' ')"; input keyevent HOME; sleep 2; done
