# lenteur ou panne : ferme TOUT le simulateur puis le rouvre a neuf (jamais adb reboot). A lancer en tache de fond ; ensuite attend.sh puis apres.sh
bash "$(dirname "$0")/ferme.sh"; sleep 2; exec bash "$(dirname "$0")/ouvre.sh" "$@"
