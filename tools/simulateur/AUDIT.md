# Méthode d'audit (complet : seulement à la demande de l'utilisateur)

Pourquoi : des défauts sont arrivés jusqu'à l'utilisateur parce que chaque nouveauté n'était essayée que dans son cas normal, lentement, et jugée sur des photos.
Une photo ne montre ni un saut, ni un clignotement, ni un appui perdu.

## Règles

1. Toute nouveauté est essayée vite, à deux doigts, interrompue, répétée, et PENDANT les autres (tableau ci-dessous).
2. Une animation se juge sur un film, image par image, jamais sur une photo.
3. Prouver que l'essai voit le défaut : refaire d'abord le défaut, ou un film témoin. Le faux panneau de volume se peint en violet vif pour être compté sur chaque image.
4. Vérifier que la version essayée est la bonne : une compilation ratée laisse l'ancienne en place. Pour le volume, il faut la version compilée avec `-Faux` : la vraie n'entend pas le faux volume et laisse voir le panneau violet.
5. Un ralentissement se mesure sur un simulateur frais, puis avec la version publiée comme témoin.
6. Un « ne répond pas » : comparer les heures. Si `systemui` et la carte sont figés au même moment, c'est le simulateur. Preuve dans `dumpsys dropbox --print data_app_anr` : le fil `RenderThread` attend `QemuPipeStream` (la carte graphique du PC). La fausse carte Waze, qui défile sans arrêt, occupe à elle seule l'affichage du simulateur ; au repos, le launcher doit dessiner 0 image (`dumpsys gfxinfo ma.passat.mib`).
7. Après une correction, repasser sur la version finale seulement ce qu'elle touche.
8. UN essai à la fois : `essais/un.sh nom "arguments" début` contrôle le simulateur avant et après, et signale les photos identiques. Regarder chaque planche avant de lancer la suivante (le 25 décembre 2026, des essais lancés à la chaîne ont tourné sur un simulateur en panne, et c'est l'utilisateur qui l'a vu).
9. Image noire, blanche, mélangée ou élément disparu : d'abord soupçonner le simulateur. Preuve : ouvrir les Paramètres d'Android et photographier ; si une ancienne image du launcher s'y voit, ou si la carte Google a perdu son fond, c'est sa mémoire d'images. Le fermer (`essais/ferme.sh`), le rouvrir, refaire l'essai : ne conclure à un défaut du launcher que s'il revient.
10. Ne jamais juger une planche sans vérifier qu'elle vient d'être faite.

## Liste

| Partie | À essayer | Pendant |
|---|---|---|
| Volume | `+` / `−` répétés, glissements rapides, deux doigts, 0, maximum, muet, bouton du bas | changement de page, menu ouvert, fenêtre ouverte, jour / nuit, marche arrière |
| Pages | balayage court, long, repris en route, bouton du bas appuyé trois fois | volume, retour à l'accueil |
| Accueil / Retour | appui long et court sur une tuile 0,05 à 1,2 s après « Accueil » | retour d'une appli, menu ouvert |
| Moniteur : page | arrivée et départ par balayage (court, long, repris) et par le bouton du bas, depuis chacun des 3 onglets ; onglet gardé au retour | voiture qui roule, volume, menu, jour / nuit |
| Moniteur : onglets | les 6 passages, filmés ; appuis très rapides, même onglet deux fois, à deux doigts, balayage qui part des onglets ou d'une tuile | animation en cours, jour / nuit, marche arrière, départ de la page |
| Moniteur : valeurs | rien reçu (« -- »), arrêt, vitesse fixe, boucle 0 à 130, messages lents (1000 ms) et rapides (50 ms), voiture qui se tait, contact coupé puis remis | chaque onglet |
| Moniteur : état | ceinture, lave-glace, frein (vert / rouge, jamais jaune), carburant sous 10 L ; alertes seulement quand il faut | 3 styles × 2 couleurs, jour et nuit |
| Moniteur : 0 à 100 | temps juste, appui long efface, appui court non, gardé après redémarrage de l'appli | |
| Moniteur : repos | aucune image dessinée quand la page n'est pas visible (appli ouverte, autre page, écran éteint) | voiture qui roule |
| Page Performance | ouverture et fermeture (bouton, Retour, touche Accueil, changement de page, ouverture d’une appli), appuis rapides ; Moteur / Off-road par balayage et par titre ; jauges glissées vers le haut et le bas, rafales, à deux doigts : 4 informations sans doublon, choix gardé ; retour à la voiture par balayage ; styles Relief et Sport ; page gardée quand le service est coupé puis remis, même dans les 3 min après l’allumage | voiture qui roule, menu, volume, jour / nuit, clim, radar, porte, marche arrière, contact, appli du démarrage |
| Tuiles | appui, appui long, changer l'appli, widget ; 5 styles, jour et nuit | radio, musique, Bluetooth, CarPlay, rien |
| Lecteur du haut | 3 styles, jour et nuit, titre très long | les mêmes sources |
| Menu | pages, déplacer, renommer, masquer, remettre d'origine | volume, marche arrière |
| Réglages | chaque page, chaque onglet, chaque option, Diagnostic, Infos voiture, « Tout remettre à zéro » (annuler) | jour et nuit |
| Marche arrière, contact | début et fin | volume, menu, fenêtre, balayage |
| Système | redémarrage filmé, service d'accessibilité coupé puis remis, appli installée / retirée, panneau tiré vers le bas | |
| Moniteur : temps réel | film des 3 onglets avec des messages comme dans la voiture (`--ei rythme 600 --ez gros true`) : rapport, régime, vitesse, puissance, couple, moyenne et note bougent sans attendre ni sauter ; aucun faux rapport | montée des rapports, freinage, arrêt |
| Moniteur : trajet | moyenne et note gardées si l'appli est tuée (`kill` en root) puis relancée ; remises à zéro au contact ; note gelée à l'arrêt | voiture qui roule |
| Moniteur : question à la voiture | `write(1281, 144, 2, {65, 1})` et `{65, 3}` seulement, jamais une autre | ouverture de l'onglet État |
| CarPlay | titre par Bluetooth, par ZLINK (`fausse.morceau`), « suivant », lecture / pause, départ du téléphone, ZLINK absente puis relancée | volume, jour / nuit, changement de page |
| GPS plein écran | ouvert depuis la tuile et depuis les réglages ; retour filmé depuis les tuiles et la page voiture : la carte ne passe jamais sur la barre du bas, elle arrive déjà à sa taille (environ 2 s) ; guidage réel : la carte n'est pas réduite de force ; porte, radar, clim, volume par-dessus ; image flottante | jour et nuit, marche arrière |
| Radio | radio d'origine et NavRadio, boutons, station inconnue, logo, émission, vieux nom RDS refusé, fréquence cachée | 3 styles du lecteur, jour et nuit |
| Radio d'origine | elle s'ouvre seule : NavRadio la remplace, 3 fois au plus, jamais en marche arrière ; ouverte exprès : laissée | contact |
| Appli au démarrage | filmée au contact depuis les 3 pages, jour et nuit : on ne doit jamais la voir ; interrompue par la marche arrière, le menu, le volume, un appui, une autre appli | délai 5, 10, 20, 30 s, « Aucune » |
| Performance en plein écran | double appui (aussi sur un titre, au bord, trois fois de suite), retour, Accueil, balayage, marche arrière, contact ; volume, clim, radar, portes dans la bande, l'une après l'autre et ensemble ; volume ouvert PENDANT l'entrée et la sortie ; panneau d'origine en retard (`vf1.sh tard`) ; réglages « D'origine » | jour / nuit, voiture qui roule |
| Volume : réponse de l'écran | confirmation discrète, réponse lente (`--ei retard 1500`), touches du volant pendant que le doigt glisse | les 3 pages |
| Fenêtres | ouverture et fermeture filmées (Annuler, à côté, sur la barre du haut, Retour) : fondu, barre du haut en même temps ; fenêtre sur fenêtre ; clavier | marche arrière, Accueil, jour / nuit |
| Portes, radar, clim, volume (Réglages → Fenêtres) | les 2 styles et « D'origine » × jour / nuit, sur l'accueil, la page voiture, la carte et une autre appli ; durées (clim 8 / 6 / 4 / 2 s, radar 3 s, « Tout est fermé » 1 s, volume 2,5 s) ; appui dedans, dehors ; bouton haut-parleur du radar ; portes : chaque combinaison, inversion `SYSTEM_DOOR` ; clim : LO, HI, éteinte, sièges ; messages en rafale ; service coupé, d'origine coupée ou non | marche arrière, volume, menu, fenêtre `Dlg`, jour / nuit, changement de page, appli du démarrage, retour à l'accueil |
| Fenêtres : format selon l'endroit | accueil : plein milieu ; toute appli plein écran, nos réglages compris : Bandeau et Fenêtre, sauf « D'origine » ; changement d'endroit pendant qu'elles sont ouvertes | ouverture de l'appli du démarrage |
| Fenêtres : conseil des Réglages | « À couper », « À rallumer », « Bien réglées » selon `AIR_POPUP_WINDOW`, `SYSTEM_DOOR2`, `SYSTEM_FRONT_FRADAR` (`settings put system …`) ; la ligne ouvre `originalCarFragment` | |
| Fenêtres : ordres à la voiture | `write(1281, 198, 2, {0, 0 ou 1})` seulement à l'appui sur le haut-parleur, jamais seul | radar affiché |
| Diagnostic | tout sur un écran, colonnes lisibles | CarPlay branché, radio, rien |
| Météo | à jour, sans Internet, trop vieille, nuit, sans position | jour et nuit |
| Mise à jour | de la version publiée à la nouvelle : réglages, apparence, rapports appris gardés | |
| Hasard | `monkey` sur le launcher et la carte, avec volume et marche arrière en même temps, plusieurs milliers de gestes | mémoire et nombre de fenêtres avant / après |

Simulateur lent ou en panne : le fermer complètement et le ROUVRIR, jamais `adb reboot` (demande de l'utilisateur), puis refaire la mesure ; le faire aussi par précaution tous les 10 à 12 essais (panne vue après 17 min) ; ne jamais corriger le code sur une mesure faite sur un simulateur fatigué.

Limites du simulateur : la touche Retour envoyée par `adb` ne passe pas par le service d'accessibilité ; l'appli Paramètres d'Android interdit les fenêtres superposées (le glissement de la carte s'y voit au retour) ; pas de vrai son, ni de vrai Waze, ni de vraie caméra.

Pièges des essais : la fausse voiture n'annonce que les changements ; la clim ne s'ouvre qu'au 2e message différent ; la radio d'origine n'est remplacée que 3 fois par minute ; `logcat -d` peut bloquer (`timeout`, `-t`) ; tuer le launcher (`kill`) a précédé deux pannes d'image : passer plutôt par ses réglages. `essais/reel.pl` et `taches.sh` donnent à la copie d'essai la vraie liste des applis, comme dans la voiture (« réels » dans le diagnostic).

## Audit du 27 décembre 2026 (avant la 5.2)

Code du nouveau relu en entier, ordres envoyés à la voiture comparés au système du TS10S, puis chaque partie essayée, 5 200 gestes au hasard, mise à jour par-dessus la 5.1 publiée, et une deuxième fois toute la série sur le code final.

Pièges trouvés cette nuit-là, à relire avant le prochain audit :

- Après CHAQUE réouverture du simulateur : `apres.sh` (sinon `taches.sh` ne tourne pas, la carte ne revient pas dans sa tuile et l'essai ne vaut rien). `sain.sh` le contrôle.
- `am force-stop` du launcher coupe aussi son service d'accessibilité : tout ce qui suit est faux. Le remettre (`settings put secure enabled_accessibility_services …`). `sain.sh` le contrôle.
- Le vrai `VW-Launcher.apk` n'entend pas la fausse voiture : il ne sert qu'aux essais de mise à jour. Pour tout le reste, la version d'essai, compilée du même code avec le faux `TWUtil`.
- Un essai lancé sans son argument (`rl1`, `rl2`, `rm1`…) ne fait rien et dit « erreurs 0 ». Vérifier qu'il a produit une photo ou un film.
- Réponse au-dessus de 900 ms à `sain.sh` : simulateur essoufflé, l'essai ne compte pas ; fermer et rouvrir.
- Diagnostic est dans Système → Avancé (1186,51 puis 980,405), « Tout remettre à zéro » aussi (520,494). Les vieux essais tapaient à côté.
- Au démarrage, écran noir de 10 à 18 s dans le simulateur, avec la 5.1 comme avec la 5.2 : Android n'a pas encore donné la main au launcher.

Nouveaux essais : `ta3`, `ta4`, `ta5` (nos Réglages juste après Accueil ou pendant l'appli du démarrage), `fu1` (fuite d'images), `ge1`, `ge2` (temps de calcul), `qc8` (GPS plein écran et appli qui s'ouvre), `sb6` (balayage juste après une validation).

## Audit complet du 26 décembre 2026 (page Performance, avant la 5.0)

Toute la liste ci-dessus, un essai à la fois, planches et films regardés. Final : 7 500 gestes au hasard en 3 séries (même processus, 0 plantage du launcher), mémoire stable sur Performance en roulant (87 → 82 Mo), vraie « Tout remettre à zéro », mise à jour signée par-dessus la 4.9 publiée (réglages, service gardés), porte ouverte au démarrage à froid, météo sans Internet. Une 4e série a été arrêtée par Google Maps (« ne répond pas »), sur un simulateur chargé. Corrigé : volume lent à répondre, balayage perdu pendant une fermeture, appuis perdus quand l’appli du démarrage s’ouvre, pastilles vertes à tort, fausse montée, « NaN % » du diagnostic, Off-road oubliée quand l’accueil se redessine, Performance et menu fermés quand le service revenait dans les 3 min après l’allumage (`inFront`).

Limites connues : panneau d’Android (2e glissement) refermé tout seul 2 fois sur un simulateur surchargé, cause inconnue ; une autre appli ouverte hors du launcher moins d’un quart de seconde après un appui sur la carte laisse la carte par-dessus (Accueil répare) ; un appui pendant l’ouverture de l’appli du démarrage peut répondre 1,2 s plus tard. Rien n’a été essayé dans la voiture.

Outils : `tools/essais_calcul.sh` (calculs, sans simulateur) ; `dem.sh` et `bo.sh` se lancent à la main dès la réouverture ; `pose.sh` rend les droits après une installation neuve ; `qe9.sh` = vraies touches (`uinput`) ; `nmea.sh`, `gps.sh` ; `--ei phares 1|0`. Ne jamais tuer le launcher (`kill`) dans un essai : anciennes images ensuite ; seuls quelques vieux essais le font encore, rouvrir le simulateur après. Noms courts interdits dans `screencap` / `screenrecord` directs (l’analyse des médias tourne en boucle) : passer par `lib.sh`. La fausse NavRadio se met elle-même derrière : ce n’est pas un défaut.

## Audit du 26 décembre 2026 (version finale avant la 4.9)

Code final compilé et installé à 0 h 49, plus rien modifié ensuite. Chaque essai du dossier `essais` passé sur cette version, un par un, planches et films regardés : 0 plantage, 0 « ne répond pas » ; 5 000 gestes au hasard, même processus ; mémoire revenue au point de départ (72,8 → 72,7 Mo, 6 fenêtres) ; 0 image dessinée au repos. Corrigé pendant cet audit : retour du GPS plein écran (carte trop grande sur la barre du bas), guidage réduit de force, double choix d'appli par un double appui, liaison à l'écran mal fermée. Une seule anomalie inexpliquée : le 2e glissement du haut n'a pas ouvert le panneau une fois sur 16. Non essayé : pose d'un widget Android (dispense de l'utilisateur), et tout ce qui dépend de la vraie voiture. Mise à jour par-dessus la 4.8 publiée : réglages, service et accueil par défaut gardés.

## Audit complet du 25 décembre 2026 (avec les fenêtres)

Toute la liste ci-dessus ; 5 000 gestes au hasard avec portes, climatisation, radar, volume, marche arrière et voiture en marche : aucun plantage, 54 à 96 Mo, aucune fenêtre gardée en mémoire, 0 image au repos. Installation par-dessus la 4.8 et retour : réglages gardés. Défauts corrigés : voir CLAUDE.md. Non essayé : pose d'un widget Android. Reste à voir dans la voiture : réglages d'origine du TS10, sens du bit SYNC, ordre gauche / droite du radar, climatisation éteinte, fluidité.

Essais ajoutés au 2e passage : durées de chaque fenêtre au chronomètre (clim 8 / 6 / 4 / 2 s, radar 3 s, « Tout est fermé » 1 s, message répété = rien) ; film des fermetures (le fondu doit se voir) ; ombre de la pochette du haut après un glissement vers le bas, une marche arrière et les deux à la suite ; diagnostic sur un seul écran avec « Trames » et « Clim reçue ». Après chaque réinstallation, fermer puis rouvrir le simulateur avant de prendre des photos.

Témoin violet (31 décembre 2026) : la page voiture et les autres pages cachent le panneau d'origine ; il ne se voit que sur le bas de la page des tuiles ou sur une autre appli. Un « 0 image violette » ne vaut que là, avec un film témoin où le violet EST compté.

## Audit du 31 décembre 2026 (avant la 5.4.6)

Tout le code relu ; volume, plein écran, portes, clim, radar, au revoir, CarPlay, 10 couleurs, réglages jour et nuit ; 5 000 gestes au hasard (même processus, 0 erreur) ; mise à jour par-dessus la 5.4.5 publiée (réglages et service gardés). Nuit / jour : images en retard 16 et 31 % (5.4.5), 4 à 5 et 5 à 17 % (5.4.6), même simulateur.

Pièges : `r` est une commande du shell (`fc`), jamais un nom de fonction dans un essai ; un film de 72 s fatigue la carte graphique du simulateur, trois à la suite l'ont figée (« ne répond pas », `QemuPipeStream`, SystemUI compris) ; un simulateur fatigué filme 3 fois moins d'images et cache donc les défauts d'une image : ne comparer que des films pris sur un simulateur neuf ; une couleur laissée par un essai donne « MALADE 7 % » à `sain.sh`.
