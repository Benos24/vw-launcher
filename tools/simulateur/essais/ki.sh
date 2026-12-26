. /data/local/tmp/lib.sh; s ki1_mnt; dumpsys window | grep -E "mCurrentFocus|mDreaming|isOnScreen" | head -3; dumpsys power | grep -m1 mWakefulness; dumpsys activity activities | grep -m2 topResumed
am start -n com.google.android.deskclock/com.android.deskclock.DeskClock >/dev/null 2>&1; sleep 2; s ki2_horloge; am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 2; s ki3_android; home; sleep 1; s ki4_accueil
logcat -d | grep -iE "EGL|gralloc|HostConnection|OpenGLRenderer|SurfaceFlinger" | grep -iE "err|fail|lost|bad" | tail -8; fin
