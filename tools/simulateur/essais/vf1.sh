# panneau volume d'origine (violet) et plein ecran de Performance : il ne doit JAMAIS se voir. film vf1_$1.mp4 : plein | sort | entre | balaye | tuiles
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
r1() { am broadcast -n com.tw.service/.R1 -a fausse.radio "$@" >/dev/null; }
v() { r1 --ei vol $1 --ei haut $2 & a=$!; am broadcast -a fausse.radio --ei vol $1 >/dev/null; wait $a; }
page 0; t 899 676; sleep 1.6; [ $1 = entre ] || { dd 640 300; sleep 2; }
[ $1 = tard ] || command screenrecord --time-limit 8 --bit-rate 12000000 $F/vf1_$1.mp4 & R=$!; sleep 1.3
case $1 in plein) v 9 58; sleep .3; v 12 0; sleep .5; s vf_$1; sleep 3.4; v 14 58;;
sort) v 9 58; sleep .3; v 11 58; sleep .4; dd 640 300; sleep .7; s vf_$1;;
entre) v 9 58; sleep .3; v 11 58; sleep .4; dd 640 300; sleep .9; s vf_$1;;
balaye) v 9 58; sleep .3; v 11 58; sleep .3; d 0,0,300,300,300,1100,300; sleep .8; s vf_$1;;
tard) input keyevent HOME; sleep 1; input swipe 300 400 900 400 160; sleep 1.5; input swipe 300 400 900 400 160; sleep 1.5; command screenrecord --time-limit 8 --bit-rate 12000000 $F/vf1_$1.mp4 & R=$!; sleep 1.3; am broadcast -a fausse.radio --ei vol 9 >/dev/null; sleep .8; r1 --ei vol 9 --ei haut 58; sleep .4; s vf_$1;;
temoin) monkey -p com.google.android.deskclock 1 >/dev/null 2>&1; sleep 2; r1 --ei vol 9 --ei haut 58; sleep .5; s vf_$1;;
tuiles) v 9 58; sleep .3; v 11 58; sleep .3; d 0,0,250,300,300,1100,300; sleep .3; d 0,0,250,300,300,1100,300; sleep .8; s vf_$1;; esac
wait $R; sleep .5; fin
