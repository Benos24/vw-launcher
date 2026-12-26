# lecteur du haut (3 styles) avec radio puis musique, et les 8 couleurs + 3 fonds : une photo de la page voiture chacun
. /data/local/tmp/lib.sh; logcat -c
b --ei source 1; am broadcast -a fake --ei src 1 >/dev/null; b --ei freq 10030 --es rds HITRADIO
for y in 330 490 160; do set1; t 128 125; sleep .3; t 772 51; sleep .5; t 500 $y; sleep .4; input keyevent HOME; sleep 1.2; s qe2_l$y; done
b --ei source 0; am broadcast -a fake --ei src 0 >/dev/null; n=0
for p in "387 503" "465 503" "543 503" "308 566" "387 566" "465 566" "543 566"; do n=$((n+1)); set1; t 128 125; sleep .3; t $p; sleep .6; input keyevent HOME; sleep 1.1; page 1; s qe2_c$n; done
set1; t 308 503; sleep .4; t 925 560; sleep .6; input keyevent HOME; sleep 1.2; s qe2_f1; set1; t 1148 560; sleep .6; input keyevent HOME; sleep 1.2; s qe2_f2; set1; t 703 560; sleep .6; input keyevent HOME; sleep 1; grep -oE '"(accent|bg|theme|mini_style)[^/]*' $X; fin
