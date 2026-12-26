. /data/local/tmp/lib.sh; G=com.google.android.apps.maps
no() { echo "-- $1"; dumpsys notification --noredact | grep -A40 "NotificationRecord.*pkg=$G" | grep -E "NotificationRecord|category=|flags=|android.title=|android.text=" | head -8; }
input keyevent HOME; sleep 1; no "sans guidage"; settings get global airplane_mode_on; ping -c1 -W2 8.8.8.8 | tail -2 | head -1
am start -a android.intent.action.VIEW -d "google.navigation:q=33.5950,-7.6180" $G >/dev/null 2>&1; sleep 9; s gu1; no "guidage"; input keyevent HOME; sleep 1.5; s gu2; dumpsys activity activities | grep -E "^ *\* Task\{.*$G" | head -2 | cut -c1-200; sleep 4; s gu3; no "accueil"; dumpsys package $G | grep -i "versionName" | head -1
