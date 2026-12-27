# une appli s'ouvre toute seule (appel, CarPlay) $2... secondes apres Accueil : combien de temps notre page reste-t-elle dessus ? $1 = 1 page voiture, 0 tuiles
. /data/local/tmp/lib.sh; logcat -c; p=$1; shift
page $p; sleep 4
for d in "$@"; do input keyevent HOME; sleep $d
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; a=$(date +%s%N | cut -c5-16); v=0
for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14; do
dumpsys window windows > ta.txt; n=$(( ($(date +%s%N | cut -c5-16)-a)/1000 ))
c=$(awk '/^  Window #/{w=$0} /mAttrs=.*\(0,88\)\(1280x5/{at=1} /mViewVisibility=/{ if (at && w ~ /VW Launcher/ && $1=="mViewVisibility=0x0") k++; at=0 } END{print k+0}' ta.txt)
[ $c -gt 0 ] && v=$n; sleep .15; done
echo "ouverte $d s apres Accueil : notre page encore dessus a $v ms (sur $n)"; [ $d = $1 ] && s dessus; input keyevent HOME; sleep 4; done
fin
