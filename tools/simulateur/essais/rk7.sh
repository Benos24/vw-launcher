. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 0
g() { dumpsys gfxinfo $P reset >/dev/null; }
mes() { echo "$1 : $(dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|90th|99th" | head -4 | sed 's/.*: //' | tr '\n' ' ')"; }
page 0; for n in 1 2; do g; for i in 1 2 3 4; do t 1123 44; sleep 1.2; done; mes "changer de page, arretee $n"; done
page 1; g; for i in 1 2 3; do t 899 676; sleep 1; t 899 676; sleep 1; done; mes "Performance, arretee"
b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 1; g; for i in 1 2 3; do t 899 676; sleep 1; t 899 676; sleep 1; done; mes "Performance, en marche"; b --ei rouler 0; fin
