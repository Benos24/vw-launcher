# Tuiles Neon : violet de nuit avec lecteur Carte, puis de jour ; tuiles, radio, Conduite, Performance ; finit au theme par defaut
. /data/local/tmp/lib.sh
logcat -c; logcat -b events -c
R() { set1; sleep 1.5; t 126 128; sleep 1; t 590 50; sleep 1; }
R; t 971 492; sleep .7; t 777 50; sleep .7; t 757 492; sleep .7; t 1080 418; sleep 1; home; page 0; sleep 1; s a_nuit
page 1; sleep 1; t 1032 44; sleep 1.5; s b_conduite
R; t 1058 554; sleep .7; t 1080 418; sleep 1; home; page 0; sleep 1; s c_jour
am broadcast -a fake --ei src 1 >/dev/null; b --ei source 1; b --ei freq 9120; sleep 1.5; s d_radio_jour
page 1; sleep 1; t 1032 44; sleep 1.5; s e_conduite_jour; t 899 676; sleep 1.5; s f_perf_jour
am broadcast -a fake --ei src 0 >/dev/null; b --ei source 0
R; t 555 554; sleep .7; t 1089 294; sleep .7; t 1080 418; sleep 1; home; page 1; sleep 1; s g_defaut
fin
