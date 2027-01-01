# clim 3D : une suite de messages, film et journal. cl2.sh nom secondes "octets@pause" ...
. /data/local/tmp/lib.sh; air() { b --ei message 1289 --es octets "$1"; }
case $1 in degivre) D="40 54 0B 19 00 00"; L="40_54_0B_19_80_00@6 40_54_0B_19_00_00@1 40_54_0B_19_40_00@7";;
ouvre) D="00 10 11 13 00 00"; L="40_54_11_13_00_00@5.5 40_54_0B_13_00_00@5.2 40_34_0B_13_00_00@5";;
vitre) L="40_94_0B_19_00_00@7 60_94_0B_19_00_00@6.5";;
ac) D="00 54 0B 19 00 00"; L="40_54_0B_19_00_00@6 58_54_0B_19_00_00@7.5";;
siege) L="40_54_0B_19_00_10@1.2 40_54_0B_19_00_20@1.2 40_54_0B_19_00_30@5.5 40_54_0B_1F_00_30@5.5";;
fin) L="40_54_13_13_00_00@5 40_57_13_13_00_00@4.7 00_10_13_13_00_00@4.5";; esac
input keyevent HOME; sleep 1; acc ON; b --ei rouler 0 --ei etat 32 --ei rythme 600 --ez gros true; sleep 2; air "${D:-40 54 0B 19 00 00}"; sleep 9; logcat -c
[ -z "$2" ] || screenrecord --time-limit $2 --bit-rate 12000000 $1.mp4 &
sleep 1; for x in $L; do air "$(echo ${x%@*} | tr _ ' ')"; sleep ${x#*@}; done; wait
logcat -d | grep -E "VWC|FATAL|W VW" | cut -c19-200; fin
