. /data/local/tmp/lib.sh; logcat -c; b --ei rouler 1 --ei rythme 1000 --ez gros true; page 2; sleep 3; s sv1; b --ei rouler 0; page 1
settings put secure enabled_accessibility_services ''; sleep 6; s sv2; dumpsys window windows | grep -E "Window #|mFrame=|frame=" | grep -A1 -E "passat|StatusBar|maps" | cut -c1-170 | head -40
input swipe 300 400 900 400 160; sleep 1.5; s sv3; t 1003 676; sleep 1.5; s sv4; t 1003 676; sleep 1.5; s sv5; t 640 676; sleep 1.5; s sv6; settings put secure enabled_accessibility_services $P/$P.HomeService; sleep 3; s sv7; home; s sv8; fin
