# trajet : fenetre, valeurs reprises du tableau de bord, suivi, remise a zero ; rapports. Attendre 20 s apres « acc ON » : l appli de demarrage ferme la fenetre
. /data/local/tmp/lib.sh; logcat -c; home; acc ON; b --ei rouler 90 --ei rythme 386 --ez gros true; sleep 20; t 247 44; sleep 2; s tj1_1
t 600 575; sleep 1.3; input text 163.4; t 1205 572; sleep .4; input text 6.0; t 1205 572; sleep .4; input text 95; sleep .4; s tj1_2
t 920 370; sleep 1.2; s tj1_3; sleep 8; s tj1_4; t 899 676; sleep 2; s tj1_5
t 247 44; sleep 1.5; t 850 575; sleep 1.2; s tj1_6; t 640 370; sleep 1.2; s tj1_7; sleep 4; s tj1_8; t 600 575; sleep 1.2; t 890 152; sleep 1.5; s tj1_9; t 353 370; sleep 1; t 247 44; sleep 1; fin
