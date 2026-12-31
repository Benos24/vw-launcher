# panneau de volume d'origine, premiere ouverture juste apres etre passe dans une autre appli : 10 fois, a compter avec violet.py. $1 = nom du film, $2 = temoin : sans notre message, le violet DOIT se voir
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
command screenrecord --time-limit 72 --bit-rate 6000000 $F/vh1_$1.mp4 & R=$!; sleep 1.5
lui() { am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol $1 --ei haut 58 >/dev/null; }
for i in 1 2 3 4 5 6 7 8 9 10; do am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 1.8; lui $((i+5)) & Z=$!; [ -z "$2" ] && am broadcast -a fausse.radio --ei vol $((i+5)) >/dev/null; wait $Z; sleep 3.1; input keyevent HOME; sleep 1.2; [ -n "$2" ] && [ $i = 3 ] && break; done; [ -z "$2" ] && wait $R || { kill -2 $R; sleep 1; }; s vh1; fin
