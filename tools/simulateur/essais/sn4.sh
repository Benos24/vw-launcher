# Ancien lecteur (selon la source) de jour, musique et radio ; Conduite et Performance de nuit ; finit au theme par defaut
. /data/local/tmp/lib.sh
logcat -c; logcat -b events -c
F="am broadcast -a fake --ei src"
R() { set1; sleep 1.5; t 126 128; sleep 1; t 590 50; sleep 1; }
R; t 1058 554; sleep .7; t 933 50; sleep .7; t 1058 554; sleep .7; s a_option_jour; t 1080 418; sleep 1; home; page 0; sleep 1; s b_source_jour
$F 1 >/dev/null; b --ei source 1; b --ei freq 9120; sleep 1.5; s c_radio_jour; $F 0 >/dev/null; b --ei source 0
R; t 555 554; sleep .7; t 1089 294; sleep .7; t 1080 418; sleep 1; home; page 1; sleep 1; t 1032 44; sleep 1.5; s d_conduite; t 899 676; sleep 1.5; s e_perf; page 0; sleep 1; s f_tuiles
fin
