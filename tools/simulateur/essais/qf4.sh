. /data/local/tmp/lib.sh; logcat -c; page 0
input swipe 890 250 890 250 800; sleep .8; t 840 430; sleep 2; t 428 234; sleep 2.5; s qf4_a; t 926 464; sleep 2.5; page 0; s qf4_b; t 1092 676; sleep 1.2; s qf4_c; t 1092 676; sleep 1; page 1; page 0; s qf4_d; rev 1; sleep .8; rev 0; sleep 1.5; s qf4_e
input swipe 890 170 890 170 1000; sleep 1; s qf4_f; grep -o 'widget[^<]*' $X; fin
