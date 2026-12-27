# fluidite du balayage Conduite / Etat (15 s)
. /data/local/tmp/lib.sh; home; t 248 44; sleep 1.5; dumpsys gfxinfo $P reset >/dev/null
i=0; while [ $i -lt 6 ]; do input swipe 1000 400 300 400 250; sleep .6; input swipe 300 400 1000 400 250; sleep .6; i=$((i+1)); done
dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th|90th" | grep -v gpu | head -4 | tr '\n' ';'; screencap -p > sk10.png; input keyevent HOME; fin
