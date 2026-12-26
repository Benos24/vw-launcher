# widget posé pour de vrai, jour/nuit, enlevé ; Chrome retiré puis remis, menu ouvert ; Rechercher sans puis avec Internet
. /data/local/tmp/lib.sh; logcat -c; page 0
input swipe 890 250 890 250 800; sleep .8; t 840 430; sleep 2; t 840 575; sleep 2.5; t 926 464; sleep 2.5; s qf3_a; input keyevent HOME; sleep 1.5; page 0; t 1092 676; sleep 1.2; s qf3_b; t 1092 676; sleep 1; input swipe 890 120 890 120 900; sleep .9; s qf3_c
input keyevent HOME; sleep 1; t 640 676; sleep 1; pm disable-user --user 0 com.android.chrome >/dev/null; sleep 2; s qf3_d; pm enable com.android.chrome >/dev/null; sleep 2; s qf3_e; input keyevent HOME; sleep 1.5; t 640 676; sleep 1; s qf3_f; t 640 676; sleep .6
svc wifi disable; svc data disable; sleep 3; set1; t 128 590; sleep .7; t 1144 154; sleep 4; s qf3_g; svc wifi enable; svc data enable; sleep 9; t 1144 154; sleep 6; s qf3_h; input keyevent HOME; sleep 1; fin
