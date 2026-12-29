. /data/local/tmp/lib.sh; uptime; s pu_a; t 899 676; sleep 1.5; s pu_b; t 899 676; sleep 1.2; s pu_c; t 899 676; sleep 1.5; s pu_d; t 899 676; sleep 1
logcat -d -t 6000 | grep -iE "ma.passat.mib" | grep -iE "START u0|am_proc|Displayed|died|ANR|Slow|dropp|Killing" | tail -8 | cut -c1-200; fin
