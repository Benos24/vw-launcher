# trace du fil de dessin : clair puis sombre, plein ecran. Lu par au7.py
. /data/local/tmp/lib.sh; home; input swipe 1000 200 300 200 160; sleep 1.5; pidof $P; atrace --async_start -b 30000 gfx view >/dev/null
echo "T nuit" > /sys/kernel/tracing/trace_marker; t 157 44; sleep 1.5; echo "T jour" > /sys/kernel/tracing/trace_marker; t 157 44; sleep 1.5; t 899 676; sleep 1.5; echo "T plein" > /sys/kernel/tracing/trace_marker; t 640 360; sleep .1; t 640 360; sleep 1.2; echo "T sort" > /sys/kernel/tracing/trace_marker; t 640 360; sleep .1; t 640 360; sleep 1.2; echo "T fin" > /sys/kernel/tracing/trace_marker
atrace --async_stop -b 30000 gfx view > au7.txt; t 899 676; fin
