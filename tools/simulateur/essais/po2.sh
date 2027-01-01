# film et fluidite des nouvelles fenetres. po2.sh portes|radar [film]
. /data/local/tmp/lib.sh; logcat -c; porte() { b --ei message 1285 --es octets "$1"; }; radar() { b --ei message 1287 --es octets "$1"; }
m() { dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|95th|99th|Number Missed" | head -5 | tr '\n' ' ' | sed "s/^/$1 : /; s/ percentile//g"; echo; dumpsys gfxinfo $P reset >/dev/null; }
input keyevent HOME; sleep 1; acc ON; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; porte "00"; sleep 4; m rien >/dev/null
[ -z "$2" ] || screenrecord --time-limit 14 --bit-rate 12000000 f.mp4 &
sleep 1; if [ $1 = portes ]; then
porte "40"; sleep 1.8; m ouvre; porte "C0"; sleep 1.6; m deuxieme; porte "C8"; sleep 1.6; m coffre; porte "00"; sleep 4; m ferme
else for i in 1 2 3 4; do radar "FF 20 40 FF 64 FF FF FF FF 64"; sleep .4; done; m arriere; for i in 1 2 3 4 5 6; do radar "FF 08 40 60 64 20 05 60 FF 64"; sleep .4; done; m deux; for i in 1 2 3 4 5 6; do radar "FF FF FF FF 64 05 08 20 FF 64"; sleep .4; done; m avant; fi
wait; dumpsys meminfo $P | grep "TOTAL PSS"; fin
