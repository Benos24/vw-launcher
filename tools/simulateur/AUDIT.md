# Méthode d'audit (avant chaque version)

Pourquoi : des défauts sont arrivés jusqu'à l'utilisateur parce que chaque nouveauté n'était essayée que dans son cas normal, lentement, et jugée sur des photos.
Une photo ne montre ni un saut, ni un clignotement, ni un appui perdu.

## Règles

1. Toute nouveauté est essayée vite, à deux doigts, interrompue, répétée, et PENDANT les autres (tableau ci-dessous).
2. Une animation se juge sur un film, image par image, jamais sur une photo.
3. Prouver que l'essai voit le défaut : refaire d'abord le défaut, ou un film témoin. Le faux panneau de volume se peint en violet vif pour être compté sur chaque image.
4. Vérifier que la version essayée est la bonne : une compilation ratée laisse l'ancienne en place.
5. Un ralentissement se mesure sur un simulateur frais, puis avec la version publiée comme témoin.
6. Un « ne répond pas » : comparer les heures. Si `systemui` et la carte sont figés au même moment, c'est le simulateur.
7. Après toute correction, tout repasser sur la version finale.

## Liste

| Partie | À essayer | Pendant |
|---|---|---|
| Volume | `+` / `−` répétés, glissements rapides, deux doigts, 0, maximum, muet, bouton du bas | changement de page, menu ouvert, fenêtre ouverte, jour / nuit, marche arrière |
| Pages | balayage court, long, repris en route, bouton du bas appuyé trois fois | volume, retour à l'accueil |
| Accueil / Retour | appui long et court sur une tuile 0,05 à 1,2 s après « Accueil » | retour d'une appli, menu ouvert |
| Tuiles | appui, appui long, changer l'appli, widget ; 5 styles, jour et nuit | radio, musique, Bluetooth, CarPlay, rien |
| Lecteur du haut | 3 styles, jour et nuit, titre très long | les mêmes sources |
| Menu | pages, déplacer, renommer, masquer, remettre d'origine | volume, marche arrière |
| Réglages | chaque page, chaque onglet, chaque option, Diagnostic, Infos voiture, « Tout remettre à zéro » (annuler) | jour et nuit |
| Marche arrière, contact | début et fin | volume, menu, fenêtre, balayage |
| Système | redémarrage filmé, service d'accessibilité coupé puis remis, appli installée / retirée, panneau tiré vers le bas | |
| Hasard | `monkey` sur le launcher et la carte, avec volume et marche arrière en même temps, plusieurs milliers de gestes | mémoire et nombre de fenêtres avant / après |

Limites du simulateur : la touche Retour envoyée par `adb` ne passe pas par le service d'accessibilité ; l'appli Paramètres d'Android interdit les fenêtres superposées (le glissement de la carte s'y voit au retour) ; pas de vrai son, ni de vrai Waze, ni de vraie caméra.
