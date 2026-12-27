. /data/local/tmp/lib.sh
m() { dumpsys gfxinfo $P reset >/dev/null; for i in 1 2 3; do input swipe 1000 400 300 400 140; sleep .5; input swipe 300 400 1000 400 140; sleep .5; done; echo "$1 $(dumpsys gfxinfo $P | grep -E 'Total fr|Janky frames:|90th|99th' | grep -v gpu | tr -s ' ' | tr '\n' ';') charge $(cut -d' ' -f1 /proc/loadavg)"; }
for i in 1 2 3 4; do m calme$i; done
