# cout du style gris au demarrage du launcher : quatre icones d'applis a transformer, contre les memes en couleur
. /data/local/tmp/lib.sh; . /data/local/tmp/bm_met.sh; A="com.android.chrome com.google.android.apps.maps com.android.settings com.google.android.deskclock"
for m in true false true false true false; do logcat -c; met false $m false $A; echo "gris $m : $(logcat -d | grep -E "Displayed $P/.MainActivity" | sed 's/.*: //' | head -1) $(logcat -d | grep "Skipped" | grep " $(pidof $P) " | sed 's/.*Skipped/saut/; s/frames.*//' | tr '\n' ' ')"; [ $m = true ] && s c1; done
