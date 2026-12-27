# contact, puis nos Reglages ouverts AU DOIGT (appui long sur le bouton Accueil) $1.. secondes apres : ils doivent rester devant, meme pendant l'ouverture cachee de Color (~10 s)
. /data/local/tmp/lib.sh; logcat -c
for a in $*; do input keyevent HOME; sleep 1; page 1; acc OFF; sleep 1; acc ON; sleep $a; input swipe 640 676 640 676 900; sleep 3; s ta5_$a; dumpsys activity activities | grep -m1 -oE "topResumedActivity=.*"; sleep 1; done; input keyevent HOME; fin
