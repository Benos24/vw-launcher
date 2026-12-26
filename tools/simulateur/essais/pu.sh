. /data/local/tmp/lib.sh; logcat -c; f() { dumpsys window 2>/dev/null | grep -m1 mCurrentFocus | grep -oE "NotificationShade|passat[^ }]*|maps[^ }]*"; }
home; input swipe 640 3 640 250 200; sleep .8; s pu1; input swipe 640 3 640 300 200; f; sleep .3; s pu2; f; sleep .7; s pu3; f; sleep 1.5; s pu4; f; sleep 2; s pu5; input keyevent BACK; sleep 5; s pu6
input swipe 640 3 640 250 200; sleep .8; input swipe 640 3 640 300 200; sleep 1; s pu7; f; input keyevent BACK; fin
