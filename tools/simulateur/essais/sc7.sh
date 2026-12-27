# Tout reafficher, puis huit validations de suite (couleur + jour/nuit) : photo 1 s apres chacune ; finit au theme par defaut
. /data/local/tmp/lib.sh
logcat -c
set1; sleep 1
t 126 402; sleep 1; t 1070 50; sleep 1
t 740 124; sleep 1.5; s a_fenetre
t 862 102; sleep 1.5; s b_tout_remis
t 126 128; sleep 1; t 590 50; sleep 1
dumpsys gfxinfo ma.passat.mib reset >/dev/null
n=1
for x in 566 647 728 809 890 971 1052 1213; do
  t $x 492; sleep .6
  if [ $((n % 2)) = 1 ]; then t 1058 554; else t 555 554; fi
  sleep .6; t 1080 418; sleep 1; s v$n; n=$((n+1))
done
dumpsys gfxinfo ma.passat.mib | grep -E "Total frames|Janky frames:|50th|90th|99th" | head -5
logcat -d | grep -E "ANR in" | head
t 1089 294; sleep 1; t 1080 418; sleep 1.5; s w_defaut
fin
