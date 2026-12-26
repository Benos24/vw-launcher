# Détails : 24 h, icônes d'origine, titre caché, phares (3 niveaux), puis tout remis
. /data/local/tmp/lib.sh; logcat -c
D() { set1; t 128 125; sleep .3; t 1184 51; sleep .5; }
D; t 388 190; sleep .3; t 1132 190; sleep .3; t 1190 362; sleep .4; s qe3_1; input keyevent HOME; sleep 1.5; page 1; s qe3_2; t 640 676; sleep 1.2; s qe3_3; t 640 676; sleep .8; page 0; s qe3_4; t 1092 676; sleep .9; s qe3_5; t 1092 676; sleep .6
b --ez phares true; sleep 1; s qe3_6; for x in 936 1190 1044; do D; t $x 580; sleep .3; input keyevent HOME; sleep 1.3; s qe3_p$x; done
page 1; t 899 676; sleep 1; s qe3_7; t 899 676; b --ez phares false; sleep 1; D; t 634 190; sleep .3; t 888 190; sleep .3; t 1190 362; sleep .4; s qe3_8; input keyevent HOME; sleep 1.2; page 1; s qe3_9; fin
