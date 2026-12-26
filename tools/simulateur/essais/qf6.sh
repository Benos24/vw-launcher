. /data/local/tmp/lib.sh; logcat -c; page 0; t 1092 676; sleep 1.2; s qf6_a; page 1; page 0; s qf6_b; t 1092 676; sleep 1
input swipe 890 250 890 250 800; sleep .8; t 400 490; sleep 1.5; s qf6_c; grep -c 'widget_' $X
set1; t 128 311; sleep .8; t 1010 240; sleep .8; s qf6_d; input keyevent HOME; sleep 2; page 0; s qf6_e; t 400 300; sleep 4; s qf6_f; input keyevent HOME; sleep 3; s qf6_g; page 1; t 899 676; sleep 1; s qf6_h; t 899 676; sleep .8
set1; t 128 311; sleep .8; t 500 240; sleep .8; input keyevent HOME; sleep 6; page 0; s qf6_i; fin
