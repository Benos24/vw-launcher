# plein ecran de Performance avec les jauges Sport, puis reglage remis
. /data/local/tmp/lib.sh; logcat -c; dd() { d 0,0,50,$1,$2 0,150,50,$1,$2; }
am force-stop $P; cp $X /data/local/tmp/avant.xml; sed -i '/name="mon_dial"/d; s#</map>#<int name="mon_dial" value="1" /></map>#' $X
input keyevent HOME; sleep 7; settings put secure enabled_accessibility_services ma.passat.mib/ma.passat.mib.HomeService; sleep 2; page 0
b --ei rouler 2; t 899 676; sleep 1.6; s ph_01; dd 640 330; sleep 1.6; s ph_02
am force-stop $P; cat /data/local/tmp/avant.xml > $X; input keyevent HOME; sleep 5; settings put secure enabled_accessibility_services ma.passat.mib/ma.passat.mib.HomeService; sleep 1
b --ei rouler 0; grep -c mon_dial $X; ls -l $X; dumpsys accessibility | grep -c "Bound services:{Service"; fin
