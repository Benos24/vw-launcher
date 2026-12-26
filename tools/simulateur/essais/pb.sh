. /data/local/tmp/lib.sh; logcat -c; home; input swipe 640 3 640 250 200; sleep 1; s pb1; sleep 5.5; s pb2; input swipe 640 3 640 250 200; sleep .8; input swipe 640 3 640 300 200; sleep 1; s pb3; input keyevent BACK; sleep 6
t 1003 676; sleep 1; input swipe 640 3 640 250 200; sleep 1; s pb4; rev 1; sleep .8; s pb5; rev 0; sleep 6; s pb6
acc OFF; sleep 1; t 1092 676; sleep .3; acc ON; sleep 1; t 1092 676; sleep 14; s pb7; settings put secure enabled_accessibility_services ''; sleep 2; s pb8; settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 3; s pb9; fin
