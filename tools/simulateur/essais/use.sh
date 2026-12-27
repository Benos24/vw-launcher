# accelere l'usure : ouvre et ferme Reglages, films et photos par paquets, mesure apres chaque paquet : use.sh paquets
. "$(dirname "$0")/commun.sh"
cat > $O/paquet.sh <<'D'
. /data/local/tmp/lib.sh; i=0; while [ $i -lt 6 ]; do set1; input keyevent HOME; sleep .3; i=$((i+1)); done; screenrecord --time-limit 2 /data/local/tmp/fat.mp4; i=0; while [ $i -lt 6 ]; do screencap /data/local/tmp/z.raw; i=$((i+1)); done; rm -f z.raw fat.mp4
D
cat > $O/q.sh <<'D'
. /data/local/tmp/lib.sh; home; dumpsys gfxinfo $P reset >/dev/null; for x in 1 2 3; do input swipe 1000 400 300 400 250; sleep .4; input swipe 300 400 1000 400 250; sleep .4; done; echo "$1 : $(dumpsys gfxinfo $P | grep -E 'Janky frames:|50th' | grep -v gpu | head -2 | tr '\n' ' ')"
D
envoie $O/paquet.sh; envoie $O/q.sh
for n in $(seq 1 ${1:-3}); do timeout 60 $A shell sh $T/paquet.sh; echo "$(timeout 30 $A shell sh $T/q.sh "paquet $n" | tr -d '\r') $(powershell -NoProfile -Command '$p=Get-Process qemu-system*; "poignees $($p.Handles) fils $($p.Threads.Count) prive $([int]($p.PrivateMemorySize64/1MB))"') gpu $(nvidia-smi --query-gpu=memory.used --format=csv,noheader)"; done
