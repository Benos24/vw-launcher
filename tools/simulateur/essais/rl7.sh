# reglages, onglet Fenetres : photo, puis un appui sur $1 $2 et photo
. /data/local/tmp/lib.sh; logcat -c; set1; t 1050 50; sleep 1.5; s f1; if [ -n "$1" ]; then t $1 $2; sleep 1.5; s f2; fi; input swipe 900 600 900 150 400; sleep 1; s f3; input keyevent HOME; fin
