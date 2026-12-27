# fluidite de Conduite / Etat, sans film : arrivee sur la page, onglet Etat, ceinture
. /data/local/tmp/lib.sh; logcat -c; e() { b --ei boite 65 --es octets "01 $1"; }; G() { dumpsys gfxinfo ma.passat.mib | grep -E "Total frames|Janky frames:|50th|90th|95th|Number Missed" | head -6 | tr '\n' ';'; echo; }
b --ei rouler 0; page 1; b --ei rouler 1 --ei etat 32 --ei rythme 600 --ez gros true; sleep 4
dumpsys gfxinfo ma.passat.mib reset >/dev/null; t 1123 44; sleep 2; echo "arrivee : $(G)"
dumpsys gfxinfo ma.passat.mib reset >/dev/null; t 763 121; sleep 2; echo "etat : $(G)"
dumpsys gfxinfo ma.passat.mib reset >/dev/null; e A0; sleep 1.5; echo "ceinture : $(G)"
b --ei rouler 0; uptime; fin
