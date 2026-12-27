# « Au revoir » par-dessus le GPS en plein ecran (l'appli du demarrage passe d'abord : 10 s), puis contact remis
. /data/local/tmp/lib.sh; . /data/local/tmp/reglage.sh; logcat -c
regle '<boolean name="nav_window" value="false" />' nav_window; sleep 9
page 0; t 230 330; sleep 4; s bye4_1
b --ei boite 65 --es octets "01 00"; sleep .3; acc OFF; sleep .8; s bye4_2; b --ei boite 65 --es octets "01 21"; sleep .5; s bye4_3; b --ei boite 65 --es octets "01 00"; acc ON; sleep 1.2; s bye4_4
input keyevent HOME; sleep 1; regle '' nav_window; fin
