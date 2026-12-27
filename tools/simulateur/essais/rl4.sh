# Color au contact (film, on ne doit jamais la voir), conseil des Reglages -> Systeme -> Avance avec les reglages de la voiture, jour, puis gestes au hasard avec volume, radar et recul
. /data/local/tmp/lib.sh; logcat -c; F=/data/local/tmp
case "$1" in color) page 1; acc ON; sleep 2; command screenrecord --time-limit 12 --bit-rate 12000000 $F/rl4_color.mp4;;
conseil) settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 0; settings put system SYSTEM_DOOR2 0   # Systeme -> Avance : la phrase change avec les reglages de la voiture
av() { set1; t 128 583; sleep .5; t 1186 51; sleep .9; s $1; }
av a_voiture; input keyevent BACK; sleep .6; settings put system SYSTEM_FRONT_FRADAR 1; av b_radar_coupe; input keyevent BACK; sleep .6
settings put system SYSTEM_FRONT_FRADAR 0; settings put system AIR_POPUP_WINDOW 1; settings put system SYSTEM_DOOR2 1; av c_clim_portes; input keyevent HOME;;
hasard) page 1; (monkey -p $P --throttle 40 --pct-syskeys 0 --pct-appswitch 0 --ignore-security-exceptions -s ${2:-7} ${3:-1200} 2>&1 | tail -2) & m=$!
i=0; while [ $i -lt 12 ]; do b --ei vol $((i+3)); b --ei message 1287 --es octets "FF 0A 28 5A 64 FF FF 32 FF 64"; rev 1; b --ei message 1285 --es octets "40"; sleep .7; rev 0; b --ei message 1289 --es octets "44 7$((i%8)) 0F 11 00 21"; b --ei message 1285 --es octets "00"; b --ei message 1287 --es octets "FF FF FF FF 64 FF FF FF FF 64"; sleep .8; i=$((i+1)); done; wait $m; sleep 9; home; s z_fin; echo "fenetres $(dumpsys window windows | grep -c 'Window #.*VW Launcher') $(dumpsys meminfo $P | grep -m1 'TOTAL PSS' | cut -c1-40)";; esac
fin
