# vitesse du simulateur, toujours les memes gestes (30 s) : mesure.sh nom ; resultats ajoutes a %TEMP%\vw-essais\mesures.txt
. "$(dirname "$0")/commun.sh"; cd "$O"
cat > mesure_d.sh <<'D'
. /data/local/tmp/lib.sh; home; dumpsys gfxinfo $P reset >/dev/null
i=0; while [ $i -lt 6 ]; do input swipe 1000 400 300 400 250; sleep .5; input swipe 300 400 1000 400 250; sleep .5; i=$((i+1)); done
dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|50th|90th|99th" | grep -v gpu | head -5 | sed 's/^ *//' | tr '\n' ';'; echo
a=$(date +%s%N); for i in 1 2 3 4 5; do screencap /data/local/tmp/m.raw; done; echo "photo $(( ($(date +%s%N)-a)/5000000 )) ms"
echo "reglages $(am start -W -n $P/.SettingsActivity | grep TotalTime)"; sleep 1; input keyevent HOME; sleep 1
a=$(date +%s%N); i=0; while [ $i -lt 300000 ]; do i=$((i+1)); done; echo "calcul $(( ($(date +%s%N)-a)/1000000 )) ms"
echo "charge $(cat /proc/loadavg)"; awk "/MemAvailable|SwapTotal|SwapFree/{printf \"%s %d Mo; \", \$1, \$2/1024}" /proc/meminfo; echo; ps -A | wc -l
D
envoie "$O/mesure_d.sh"; { echo "== $1 $(date +%H:%M)"; timeout 70 $A shell sh $T/mesure_d.sh; powershell -NoProfile -Command '$p=Get-Process qemu-system*; $a=$p.TotalProcessorTime.TotalSeconds; Start-Sleep 4; $p.Refresh(); "PC au repos : {0:n0} % d un coeur, {1:n0} Mo" -f ((($p.TotalProcessorTime.TotalSeconds-$a)/4)*100),($p.WorkingSet64/1MB)'; } | tee -a mesures.txt
