. /data/local/tmp/lib.sh; logcat -c; input keyevent HOME; sleep 1; T=$1
set1; t 1012 250; sleep 1.2; i=0; for y in 125 218 311 404 497 590; do t 128 $y; sleep .9; s st${T}$i; i=$((i+1)); done
t 128 125; sleep .7; k=0; for x in $2; do t $x 51; sleep .8; s st${T}t$k; k=$((k+1)); done
input keyevent HOME; sleep 1; fin
