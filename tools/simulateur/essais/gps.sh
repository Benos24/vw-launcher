# fait rouler le GPS du simulateur : gps.sh secondes pente(%) ; 50 km/h vers le nord-est
. "$(dirname "$0")/commun.sh"
N=$1; Q=$2; H=${3:-80}; for i in $(seq 0 $N); do set -- 0 0 $(awk -v i=$i -v p=$Q -v a0=$H 'BEGIN{d=13.9*i; printf "%.6f %.6f %.1f", -7.60+d*.707/92000, 33.57+d*.707/111000, a0+d*p/100}'); $A emu geo fix $3 $4 $5 9 27 >/dev/null; sleep .93; done
