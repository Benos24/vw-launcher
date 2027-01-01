# comme gv, le zoom pare-brise seul, par dixiemes de trajet : 0 = tout fin, 1 = demi-finesse quand la camera court (version mesuree)
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; home; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 8; t 247 44; sleep 1
for m in 0 1 0 1; do
  if [ $m = 0 ]; then touch /data/local/tmp/mode0; chmod 644 /data/local/tmp/mode0; else rm -f /data/local/tmp/mode0; fi
  air "40 54 15 15 00 00"; sleep 5.5; logcat -c; air "40 94 15 15 00 00"; sleep 5
  logcat -d | grep " GPU .* V1 " | awk -v m=$m '{k=int($(NF-1)/10); z[k]=substr($(NF-3),1,2); s[k]+=$NF; n[k]++} END{printf "mode %s :",m; for(k=0;k<12;k++) printf " %s%.1f",z[k],s[k]/n[k]; print ""}'
done; rm -f /data/local/tmp/mode0; t 247 44; sleep 1; home; fin
