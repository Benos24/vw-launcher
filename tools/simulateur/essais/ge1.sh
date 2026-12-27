# figements : $1 fois Reglages, un appui, Accueil ; images de plus de 700 ms par appli, et blocages (comparer deux versions)
. /data/local/tmp/lib.sh; logcat -c; i=0
while [ $i -lt $1 ]; do am start -n $P/.SettingsActivity >/dev/null; sleep .9; t 777 50; sleep .3; t 590 50; sleep .3; input keyevent HOME; sleep 1; t 1123 44; sleep .4; i=$((i+1)); done
for q in $P com.android.systemui com.google.android.apps.maps; do for n in $(pidof $q); do echo "$q : $(logcat -d --pid=$n | grep -c Davey) longues, pires $(logcat -d --pid=$n | grep Davey | grep -oE 'duration=[0-9]+' | cut -d= -f2 | sort -rn | head -5 | tr '\n' ' ')"; done; done; logcat -d --pid=$(pidof $P) | grep Davey | head -2 | cut -c1-600; fin
