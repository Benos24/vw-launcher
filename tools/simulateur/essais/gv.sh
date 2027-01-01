# cout du zoom pare-brise pour la puce graphique, image par image (version mesuree seulement : journal « GPU »). gv.sh : 0 = neuf distances, 1 = une seule quand la camera court
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }; home; acc ON; b --ei rouler 1 --ei rythme 600 --ez gros true; sleep 8; t 247 44; sleep 1
for m in $1; do
  if [ $m = 0 ]; then touch /data/local/tmp/mode0; chmod 644 /data/local/tmp/mode0; else rm -f /data/local/tmp/mode0; fi
  air "40 54 15 15 00 00"; sleep 6; logcat -c; air "40 94 15 15 00 00"; sleep 7.5; air "40 94 19 15 00 00"; sleep 6; air "40 94 19 15 80 00"; sleep 7
  logcat -d | grep " GPU " | awk -v m=$m '{f=$(NF-2); v=$NF; k=substr(f,1,2) ($(NF-1)<60?"a":"b"); s[k]+=v; n[k]++; if(v>x[k])x[k]=v} END{for(k in s) printf "mode %s %s : %d images, moyenne %.2f ms, pire %.2f\n",m,k,n[k],s[k]/n[k],x[k]}'
done; rm -f /data/local/tmp/mode0; t 247 44; sleep 1; home; fin
