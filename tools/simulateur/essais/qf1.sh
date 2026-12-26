# retirer la touche ; raccourci du haut ajouté, utilisé, retiré ; widget Android ; Waze puis Maps ; GPS jour/nuit coupé
. /data/local/tmp/lib.sh; logcat -c; page 0
set1; sleep .5; t 128 404; sleep .8; t 1186 51; sleep .6; t 1150 185; sleep .8; s qf1_a; t 128 218; sleep .8; t 859 154; sleep 1; t 238 198; sleep .9; s qf1_b; input keyevent HOME; sleep 1.5; page 1; s qf1_c; t 1026 44; sleep 1.2; s qf1_d
t 128 218; sleep .8; t 859 154; sleep 1; t 880 102; sleep .9; t 128 311; sleep .8; t 636 490; sleep .8; t 1190 600; sleep .6; s qf1_e; input keyevent HOME; sleep 5; page 0; sleep 1; s qf1_f; t 1092 676; sleep 1.5; s qf1_g; echo "Android nuit : $(cmd uimode night)"; t 1092 676; sleep 1
set1; t 128 311; sleep .8; t 390 490; sleep .8; t 1190 600; sleep .6; s qf1_h; input keyevent HOME; sleep 5; page 0; s qf1_i
input swipe 890 250 890 250 800; sleep .8; t 840 430; sleep 2; s qf1_j; input keyevent HOME; sleep 1.5; s qf1_k; grep -oE '"(nav_pkg|slot_nav|slot_top[0-9]|gps_night)[^/]*' $X; fin
