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
