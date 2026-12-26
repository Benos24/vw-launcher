. /data/local/tmp/lib.sh; logcat -c; f() { dumpsys window | grep -m1 mCurrentFocus; }
home; input swipe 640 3 640 250 200; sleep .8; s pq1; input swipe 640 3 640 300 200; sleep .5; f; s pq2; sleep .8; f; s pq3; input keyevent BACK; sleep 7; s pq4
input swipe 640 3 640 250 200; sleep 2; input swipe 640 3 640 400 350; sleep 1; f; s pq5; input keyevent BACK; sleep 7; s pq6
page 1; settings put secure enabled_accessibility_services ''; sleep 3; s pq7; sleep 5; s pq8; settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 3; s pq9; fin
