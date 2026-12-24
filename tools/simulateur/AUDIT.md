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
| Tuiles | appui, appui long, changer l'appli, widget ; 5 styles, jour et nuit | radio, musique, Bluetooth, CarPlay, rien |
| Lecteur du haut | 3 styles, jour et nuit, titre très long | les mêmes sources |
| Menu | pages, déplacer, renommer, masquer, remettre d'origine | volume, marche arrière |
| Réglages | chaque page, chaque onglet, chaque option, Diagnostic, Infos voiture, « Tout remettre à zéro » (annuler) | jour et nuit |
| Marche arrière, contact | début et fin | volume, menu, fenêtre, balayage |
| Système | redémarrage filmé, service d'accessibilité coupé puis remis, appli installée / retirée, panneau tiré vers le bas | |
| Hasard | `monkey` sur le launcher et la carte, avec volume et marche arrière en même temps, plusieurs milliers de gestes | mémoire et nombre de fenêtres avant / après |

Simulateur lent : le fermer complètement et le relancer (demande de l'utilisateur), puis refaire la mesure ; ne jamais corriger le code sur une mesure faite sur un simulateur fatigué.

Limites du simulateur : la touche Retour envoyée par `adb` ne passe pas par le service d'accessibilité ; l'appli Paramètres d'Android interdit les fenêtres superposées (le glissement de la carte s'y voit au retour) ; pas de vrai son, ni de vrai Waze, ni de vraie caméra.

## Dernier audit complet : 24 décembre 2026

Toute la liste ci-dessus, 5 défauts corrigés (voir CLAUDE.md). 7 500 gestes au hasard avec volume et marche arrière, voiture en marche : aucun plantage, mémoire stable (57 à 70 Mo), 6 fenêtres au repos. Coût : moniteur 3 % d'un cœur en roulant, page voiture 0 % à l'arrêt. Reste à voir dans la voiture : tout ce qui vient du vrai écran (trames, volume, Waze, NavRadio, CarPlay).
