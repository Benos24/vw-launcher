# fluidite, sans photo : 8 changements de page, 6 ouvertures des Reglages ; a comparer entre deux versions
. /data/local/tmp/lib.sh; G() { dumpsys gfxinfo ma.passat.mib | grep -E "Total frames|Janky frames:|50th percentile|90th percentile" | sed 's/^ *//' | tr '\n' ';'; echo; }; R() { dumpsys gfxinfo ma.passat.mib reset >/dev/null; }
page 1; sleep 1; R; for i in 1 2 3 4 5 6 7 8; do t 1123 44; sleep 1; done; echo "pages : $(G)"
R; for i in 1 2 3 4 5 6; do am start -n $P/.SettingsActivity >/dev/null; sleep 1.2; input keyevent HOME; sleep .8; done; echo "reglages : $(G)"
logcat -d -b events | grep am_anr | grep -c $P
