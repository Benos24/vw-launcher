# film : volume touche cinq fois de suite, au moment ou il se referme ; le panneau d'origine (violet) ne doit jamais se voir. ph14.sh 2.5|2.75|2.9 (secondes entre deux)
. /data/local/tmp/lib.sh; F=/data/local/tmp/ph14_$1.mp4; rm -f $F
v() { am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol $1 --ei haut 58 >/dev/null & am broadcast -a fausse.radio --ei vol $1 >/dev/null; }
home; acc ON; sleep 14; command screenrecord --time-limit 18 --bit-rate 12000000 $F & R=$!; sleep 1
for i in 1 2 3 4 5; do v $((i+9)); [ $i = 3 ] && { sleep 1; s ph14_$1; sleep $(echo "$1 - 1.2" | bc); } || sleep $1; done
wait $R; fin
