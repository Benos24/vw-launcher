# appui sur Off-road $1 s apres le bouton Performance, dix fois : compte ceux qui sont pris (couleur du trait sous Off-road)
. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 50 --ei rythme 600 --ez gros true; page 1; n=0
for i in 0 1 2 3 4 5 6 7 8 9; do t 899 676; sleep $1; t 763 121; sleep 1.1; screencap > r.raw; v=$(dd if=r.raw bs=1 skip=$((16+(150*1280+820)*4)) count=3 2>/dev/null | od -An -tu1); echo "$i :$v"; t 899 676; sleep .8; done; s qb4a; fin
