# Préparation de la version stable 1.42.0

La version de validation est **1.42.0-beta.3**. Elle reste publiée sur le canal bêta ; aucune étiquette stable n’est créée par ce document.

## Contrôles automatisés

`./gradlew build` exécute 24 programmes de vérification. Ils couvrent notamment les calculs de fabrication, les identités d’annonces AH, les transitions de pagination, les données natives des shulkers, les dispositions des interfaces, les préférences, les atlas et l’installation des mises à jour après la fermeture d’un processus. Les régressions supplémentaires couvrent les transferts d’inventaire, les historiques incomplets, les écritures concurrentes et les réponses HTTP bloquées après réception des en-têtes.

Les cibles des injections et les appels redirigés sont comparés au bytecode de Minecraft 26.2. Ce contrôle complète la compilation ; il ne remplace pas le démarrage réel avec Fabric et les autres mods.

## Validation en jeu

Avant de publier `v1.42.0`, vérifier dans une instance Fabric avec le JAR final et le pack Minerite :

- Démarrage, menu principal, navigateur de serveurs, menu Échap et arrêt normal.
- Inventaire, Tab, aperçu des shulkers avec Maj, relâchement de Maj et retour du curseur.
- AH : annonce d’une autre page, actualisation, annonce vendue ou déplacée, confirmation et annulation.
- Fabrication : remplissage de grille, fabrication maximale, inventaire plein et recette indisponible.
- HUD : prise en main d’une pioche, changements de monde, reconnexion et sauvegarde des positions.
- Rechargement du pack, modèles de pioches, textures de minerais et cosmétiques.
- Mise à jour depuis une ancienne version : refus, acceptation, fermeture, sauvegarde et lancement suivant.

Les tests locaux peuvent vérifier les données et le démarrage hors connexion. Les transactions réelles et les réponses spécifiques au serveur nécessitent une session Minerite ; elles ne sont pas présentées comme validées par les seuls tests unitaires.

## Session réelle du 20 octobre 2026

Profil Modrinth existant, Minecraft 26.2, Fabric et pack du serveur, fenêtre de 856 × 512 pixels :

- Démarrage et connexion à `play.minerite.fr` réussis.
- Inventaire personnalisé ouvert puis fermé avec E, sans plantage.
- Appui sur Tab sans plantage ; le maintien de la touche et le contenu de la liste restent à vérifier.
- Menu Échap, modules et réglages ouverts et fermés sans plantage.
- Arrêt normal demandé et processus fermé.
- Deux défauts du navigateur corrigés : texte minuscule sur les petits boutons et état « Vérification… » conservé après réception du ping. Après remplacement local du JAR et redémarrage, les libellés « Tous » et « Favoris » sont lisibles et Minerite affiche un ping de 16 ms. Les 24 programmes de vérification passent.

La session rejoint un lobby avec inventaire vide. `/ah` et `/server` répondent « Vous n’avez pas la permission ». Les achats, la fabrication, les shulkers et la pioche en main ne sont donc pas validés par cette session. Aucune transaction n’a été effectuée.

À traiter séparément : chevauchements du HUD à cette petite résolution ; ancien pack local « Kiru Pack for Minerite » déclarant les mêmes textures dans les atlas des blocs et des objets ; rejet Cosmetica d’une signature de texture d’un joueur. Ces observations ne permettent pas encore de déclarer la version stable.
