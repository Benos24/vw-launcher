# reglages (apercu de l'accueil), retour, puis appli et retour
logcat -b crash -c; home; sleep 1; set1; sleep 1; s 1; t 700 200; sleep 1.5; s 2; input keyevent BACK; sleep 1; t 700 290; sleep 1.5; s 3; home; page 1; sleep 5; am start -n com.android.settings/.Settings >/dev/null; sleep 2; s 4; input keyevent HOME; sleep 3; s 5; :
page 1; t 157 44; sleep 2; s 6; t 247 44; sleep 2; s 7; t 247 44; sleep 1.5; t 157 44; sleep 1.5; s 8; fin
