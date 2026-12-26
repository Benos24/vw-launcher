# ouverture seule : retards, et ou ils se passent (preparation / dessin / envoi, en ms)
. /data/local/tmp/lib.sh; page 1; b --ei rouler 1 --ei rythme 600 --ez gros true
for k in 1 2; do dumpsys gfxinfo $P reset >/dev/null; for i in 1 2 3 4; do t 899 676; sleep 1; done; dumpsys gfxinfo $P | grep -E 'Total frames|Janky frames:|90th|Slow UI|Slow bitmap|Slow issue|High input|Missed Vsync' | sort -u | sed 's/  */ /g' | tr '\n' ';'; echo; done
