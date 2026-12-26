. /data/local/tmp/lib.sh; logcat -c
D() { set1; t 128 125; sleep .4; t 1184 51; sleep .6; }
lum() { dumpsys window windows | grep -A12 "ma.passat.mib/ma.passat.mib.MainActivity" | grep -o "sbrt=[0-9.]*" | head -1; }
b --ei phares 1; sleep 1; for x in 1180 936 1180 1044 1180 1044; do D; t $x 580; sleep .6; [ $x = 1180 ] && s qe5_$x; echo "$x : $(grep -o 'night_level" value="[0-9]*' $X)"; input keyevent HOME; sleep 1.5; echo "   $(lum)"; done; b --ei phares 0; sleep .5; echo "eteints $(lum)"; fin
