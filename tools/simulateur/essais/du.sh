. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2" --ez brut $3; }
n() { dumpsys window windows | grep -c "Window #.*VW Launcher"; }
ms() { read u r < /proc/uptime; e=${u%.*}; c=${u#*.}; case $c in 0?) c=${c#0};; esac; echo $((e*1000+c*10)); }
# attend l'ouverture puis la fermeture
dur() { a=$(ms); o=0; while [ $(( $(ms) - a )) -lt $2 ]; do c=$(n); if [ $c -gt $N0 ]; then [ $o = 0 ] && o=$(ms); elif [ $o != 0 ]; then echo "$1 : ouverte en $((o-a)) ms, restee $(( $(ms) - o )) ms"; return; fi; done; [ $o = 0 ] && echo "$1 : pas ouverte" || echo "$1 : toujours ouverte apres $2 ms"; }
home; sleep 1; N0=$(n)
f 33 "45 74 05 0a 02" true; sleep .2; f 33 "45 74 05 0b 02" true; dur "clim change" 10000
f 33 "45 74 05 0b 02" true; dur "clim repetee" 2500
settings put system AIR_POPUP_WINDOW 4; f 33 "45 74 05 0c 02" true; dur "clim 2 s" 4000; settings delete system AIR_POPUP_WINDOW >/dev/null
f 34 "05 04 00 00" true; dur "radar" 5000
f 34 "00 00 00 00" true; dur "radar vide" 2000
f 65 "01 21" true; dur "porte" 3000; f 65 "01 20" true; dur "porte refermee" 4000
fin
