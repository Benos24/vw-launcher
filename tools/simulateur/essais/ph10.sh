# voile qui reste apres un retour de la page voiture (version tracee). ph10.sh : au repos (sans contact), puis juste apres un contact
. /data/local/tmp/lib.sh; logcat -c; home; sleep 2
for i in 1 2; do input swipe 1000 200 300 200 200; sleep 1.5; input swipe 300 400 900 400 160; sleep 2.5; log -t PHOTO "### tour $i"; b --ei vol $((i+5)); sleep 3.4; done
acc ON; log -t PHOTO "### contact"; sleep 9; for i in 1 2; do input swipe 1000 200 300 200 200; sleep 1.5; input swipe 300 400 900 400 160; sleep 2.5; log -t PHOTO "### tour $i"; b --ei vol $((i+5)); sleep 3.4; done
logcat -d -s PHOTO | cut -c7-230 | grep -vE "prise true|page 1|frozen true" | grep -E "==|###|voile true" | tail -30; fin
