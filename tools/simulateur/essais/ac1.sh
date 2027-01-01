# accueil avec la CC en 3D : pages, balayage, Conduite, Performance, volume, jour / nuit, recul
logcat -b crash -c; page 1; s 1; dumpsys gfxinfo $P reset >/dev/null
for i in 1 2 3; do input swipe 300 300 1000 300 200; sleep .9; input swipe 1000 300 300 300 200; sleep .9; done; dumpsys gfxinfo $P | grep -m2 -E "Total frames|Janky"
t 247 44; sleep 2.5; s 2; t 247 44; sleep 1.5; t 899 676; sleep 2; s 3; t 899 676; sleep 1.5
t 991 676; sleep .8; s 4; sleep 4; t 157 44; sleep 1.5; s 5; t 157 44; sleep 1.5
rev 1; sleep 2; s 6; rev 0; sleep 2; s 7; fin
