# defile des couleurs sur l'accueil voiture : ac3 1 (moitie) ou 2 (moitie puis rouge, mode clair)
logcat -b crash -c
va() { regle "<int name=\"accent\" value=\"$(( $2 - 4294967296 ))\" />" accent; input swipe 1000 200 300 200 200; sleep 2.2; s $1; }
if [ "$1" = 1 ]; then va 1 0xFF2ED0EE; va 2 0xFF3E7BFF; va 3 0xFF19C2B0; va 4 0xFF3DDC84; va 5 0xFFFF8A1E
else va 6 0xFFB07CFF; va 7 0xFFE8E8EA; va 8 0xFFFFC62E; t 157 44; sleep 1.5; s 9; t 157 44; va a 0xFFFF3048; t 157 44; sleep 2; s b; t 157 44; sleep 1; fi
fin; grep '"accent"' $X
