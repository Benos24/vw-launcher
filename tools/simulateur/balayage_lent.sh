input motionevent DOWN 1150 480; for x in 1100 1000 900 800 700; do input motionevent MOVE $x 480; done; sleep 2; screencap -p /data/local/tmp/g1.png
for x in 600 500 400 300; do input motionevent MOVE $x 480; done; sleep 2; screencap -p /data/local/tmp/g2.png
input motionevent UP 300 480; sleep 3; screencap -p /data/local/tmp/g3.png
