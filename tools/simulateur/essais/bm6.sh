# icones refaites, sur le vrai accueil : nuit et jour, menu des applis
. /data/local/tmp/lib.sh; . /data/local/tmp/bm_met.sh; logcat -c
met false true true com.waze com.tw.color com.android.chrome com.google.android.deskclock; s i1; t 60 44; sleep 1.5; s i2; input keyevent HOME; sleep .5
met true true true com.tw.music com.google.android.dialer com.google.android.documentsui com.android.settings; s i3; fin
