. /data/local/tmp/lib.sh; logcat -c; f() { b --ei boite $1 --es octets "$2"; }
page 1; acc OFF; sleep 2; acc ON; sleep 3.6; f 65 "01 20"; f 65 "01 21"
for i in 1 2 3 4 5 6; do sleep .7; s bp$i; f 65 "01 21"; done; f 65 "01 20"; sleep 2.5; s bp7; echo "Color ouverte : $(timeout 5 logcat -d -b events -t 2000 | grep -E "START u0.*color|wm_create_activity.*color" | wc -l)"; page 0; s bp8; fin
