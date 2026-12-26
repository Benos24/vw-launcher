. /data/local/tmp/lib.sh; logcat -c; pr() { set1; t 128 125; sleep .3; t 652 51; sleep .5; t $1 $2; sleep .5; input keyevent HOME; sleep 1.5; }
n=0; for p in "762 228" "1090 228" "432 430" "762 430"; do n=$((n+1)); pr $p; page 0; s lk${n}n; t 1092 676; sleep .8; s lk${n}j; t 1092 676; sleep .6; done; pr 432 228; grep -o 'tile_look[^/]*' $X; fin
