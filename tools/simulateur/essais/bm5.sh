# ancien reglage « icones d'origine » encore enregistre : nos icones s'affichent quand meme ; onglet Tuiles sans ce choix ; page « Logo et animation » et ses etapes
. /data/local/tmp/lib.sh; . /data/local/tmp/bm_met.sh; logcat -c
met false true false com.waze com.tw.color com.android.chrome com.google.android.deskclock; page 0; sleep 5.5; s e1; t 60 44; sleep 2; s e2; input keyevent HOME; sleep 6
am start -n $P/.SettingsActivity >/dev/null; sleep 2.5; t 907 51; sleep 1; s e3; t 125 584; sleep 1; t 1188 51; sleep 1; s e4; t 400 490; sleep 1.5; s e5; t 600 400; sleep 1.5; s e6; input keyevent HOME; sleep 1; fin
