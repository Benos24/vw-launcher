# saccade nuit/jour, a comparer entre deux versions : 8 bascules avec la carte, 8 sur la page voiture
. /data/local/tmp/lib.sh; logcat -c
G() { dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th percentile|90th percentile|95th percentile|99th percentile" | sed 's/^ *//' | tr '\n' ';'; echo; }; R() { dumpsys gfxinfo $P reset >/dev/null; }
m() { R; for i in 1 2 3 4 5 6 7 8; do t 1092 676; sleep 1.3; done; echo "$1 : $(G)"; }
page 0; m carte; input swipe 900 300 300 300 160; sleep 1.5; m voiture; input swipe 300 300 900 300 160; fin
