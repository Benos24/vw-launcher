# Essais sur simulateur

- Ouvrir (PowerShell) : `& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd VW_Launcher -no-snapshot -no-boot-anim -gpu host -feature -Vulkan`. `-feature -Vulkan` retarde beaucoup la panne d'images (pilote Intel, PC de 8 Go) sans la supprimer.
- Puis, dans Git Bash : `essais/apres.sh` (prépare et contrôle), `essais/sain.sh ref` une fois sur un simulateur frais (image de référence), `essais/un.sh nom "arguments" début` pour un essai, `essais/film.sh nom début pas nombre` pour un film, `essais/ferme.sh` pour fermer. Résultats dans `%TEMP%\vw-essais`. Il faut `doigts.jar`, les fausses applis et la version d'essai installés.

- Simulateur : image Android 13 (API 33), 1280×720, densité 160, fenêtres libres activées (`settings put global enable_freeform_support 1`, puis redémarrage).
- Fausses applis (un dossier chacune, manifeste + `src`) : `waze` (affiche son temps de marche : s'il repart de 0, la carte a redémarré), `radio`, `music`, `xt` (service de commandes de l'écran), `car` (service voiture), `dofun` (launcher d'origine), `carsetting` (réglages de l'écran, avec un dossier `res`). À compiler comme l'appli (aapt2, javac, d8, apksigner avec une clé d'essai).
- Autoriser : `appops set ma.passat.mib SYSTEM_ALERT_WINDOW allow` et le service d'accessibilité `ma.passat.mib/ma.passat.mib.HomeService`. `am force-stop` coupe ce service : le désactiver puis le réactiver.
- Changer la source : `am broadcast -a fake --ei src 1` (1 radio, 3 musique, 8 Bluetooth). Marche arrière : `--ei reverse 1` puis `0`. Contact : `am broadcast -a com.unisound.intent.action.ACC_ON` (ou `ACC_OFF`).
- Titre : `am broadcast -a com.tw.music.info --es musicTitle … --es musicaArtist … --es musicPath …` puis `am broadcast -a com.tw.launcher.music_progress_duration --ei msg_music_progress 65000 --ei msg_music_duration 215000` (lecture).
- `fausse_meteo.py` : station qui change de température à chaque demande. `balayage_lent.sh` : photos d'un balayage doigt posé.

À contrôler avant chaque version : balayages rapides, menu, Waze plein écran puis Home plusieurs fois, panneau système (glisser vers le bas sur la barre du haut) ouvert puis fermé sur les deux pages, radio et musique, titre long et court.
- Radio : compiler la version d'essai avec `twutil` en plus de `src` (jamais publiée), source 1, puis `am broadcast -a fausse.radio --ei freq 10030 [--es rds MEDI1]`.
- Méthode et liste de contrôle : `AUDIT.md`.
- `doigts/Doigts.java` : gestes à un ou plusieurs doigts, à vitesse réelle. Compiler (javac, d8), copier dans `/data/local/tmp/doigts.jar`, puis `CLASSPATH=/data/local/tmp/doigts.jar app_process / Doigts doigt,début,durée,x0,y0,x1,y1…` (un argument par doigt).
- `volume` : faux panneau de volume d'origine. `am broadcast -n com.tw.service/.R1 -a fausse.radio --ei vol 9` l'ouvre, `am broadcast -a fausse.radio --ei vol 9` donne le niveau au launcher : envoyer les deux ensemble.
- Essai moteur : `--ei rouler 2` (à l’arrêt, coups d’accélérateur) avec `--ei reponse` 0 (ignore les questions), 1 (valeur neuve), 2 (valeur répétée) ou 3 (se bloque).
- Moniteur : `am broadcast -a fausse.radio --ei rouler 1` (boucle de 40 s : départ, 130 km/h, freinage) ou `--ei rouler 87` (vitesse fixe), avec `--ei litres 8` et `--ei etat 192` pour les alertes ; `--ei rythme 600 --ez gros true` pour parler comme la vraie voiture ; `--ei rouler 0` arrête la voiture. Calculs : `tools/DriveCheck.java` (commande en tête du fichier).
