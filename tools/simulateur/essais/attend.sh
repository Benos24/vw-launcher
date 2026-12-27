# attend la fin du demarrage et dit combien de temps il a pris
. "$(dirname "$0")/commun.sh"; a=$(date +%s); for i in $(seq 1 90); do [ "$(timeout 3 $A shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && { echo "ouvert en $(($(date +%s)-a)) s"; exit; }; sleep .7; done; echo "PAS OUVERT"; exit 1
