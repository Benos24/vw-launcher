# phares : trois niveaux, coupé, Performance ouverte ; puis thème par défaut
. /data/local/tmp/lib.sh; logcat -c
D() { set1; t 128 125; sleep .3; t 1184 51; sleep .5; }
lum() { dumpsys window windows | grep -A12 "ma.passat.mib/ma.passat.mib.MainActivity" | grep -o "sbrt=[0-9.]*" | head -1; }
b --ei phares 1; sleep 1; echo "phares allumes : $(lum)"; for x in 936 1190 1044; do D; t $x 580; sleep .3; input keyevent HOME; sleep 1.3; echo "bouton $x : $(lum)"; done
D; t 1190 470; sleep .5; s qe4_1; input keyevent HOME; sleep 1.2; echo "reglage coupe : $(lum)"; D; t 1190 470; sleep .5; input keyevent HOME; sleep 1.2; b --ei phares 0; sleep .7; echo "phares eteints : $(lum)"
set1; t 128 125; sleep .3; t 652 51; sleep .4; t 1090 228; sleep .3; t 536 51; sleep .4; t 465 566; sleep .4; t 1148 560; sleep .4; s qe4_2; t 424 629; sleep .8; s qe4_3; t 652 51; sleep .4; s qe4_4; t 908 51; sleep .4; s qe4_5; t 1184 51; sleep .4; s qe4_6; t 128 580; sleep .6; t 520 506; sleep .1; t 640 5; input keyevent HOME; sleep 1.2; page 0; s qe4_7; fin
