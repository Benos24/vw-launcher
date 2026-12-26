# météo vieille de 3 h sans Internet, puis Internet revient (df2_prep.sh d'abord, puis rouvrir le simulateur)
. /data/local/tmp/lib.sh; home; page 0; s df2_1; page 1; s df2_2; svc wifi enable; svc data enable; sleep 14; s df2_3; page 0; s df2_4; fin
