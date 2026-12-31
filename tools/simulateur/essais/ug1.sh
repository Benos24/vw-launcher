# defile des 10 couleurs par les vrais Reglages (Couleur puis Valider), $1 = premiere, $2 = derniere, $3 = n (nuit) j (jour)
. /data/local/tmp/lib.sh; logcat -c; page 0; input swipe 900 300 300 300 160; sleep 1
i=0; for x in 485 566 647 728 808 890 970 1051 1133 1214; do i=$((i+1)); [ $i -lt $1 ] && continue; [ $i -gt $2 ] && break
am start -n $P/.SettingsActivity >/dev/null; sleep .9; [ $i = $1 ] && { [ $3 = j ] && t 1062 555 || t 727 555; sleep .3; }; t $x 492; sleep .5; t 1090 418; sleep .5; input keyevent HOME; sleep 2; s ug_$3$(printf %02d $i); done
grep -oE 'name="(accent|day|ground)" value="[^"]*"' $X; fin
