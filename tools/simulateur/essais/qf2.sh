# Maps revient ; widget posé, vu jour et nuit, enlevé ; appli retirée puis remise pendant que le menu est ouvert ; météo trop vieille
. /data/local/tmp/lib.sh; logcat -c
set1; t 128 311; sleep .8; t 636 490; sleep .8; input keyevent HOME; sleep 5; page 0; s qf2_a
input swipe 890 250 890 250 800; sleep .8; t 840 430; sleep 2; t 840 575; sleep 2.5; s qf2_b; input keyevent HOME; sleep 1.5; s qf2_c; t 1092 676; sleep 1.2; s qf2_d; t 1092 676; sleep 1; page 1; sleep .5; page 0; input swipe 890 250 890 250 800; sleep .9; s qf2_e
input keyevent HOME; sleep 1; pm enable com.essai.radio >/dev/null 2>&1; sleep 2; t 640 676; sleep 1; input swipe 900 400 300 400 200; sleep 1; s qf2_f; pm disable-user --user 0 com.essai.radio >/dev/null 2>&1; sleep 2; s qf2_g; input keyevent HOME; sleep 1
svc wifi disable; svc data disable; sleep 3; page 1; s qf2_h; page 0; s qf2_i; set1; t 128 590; sleep .7; t 1144 80; sleep 4; s qf2_j; input keyevent HOME; svc wifi enable; svc data enable; sleep 5; fin
