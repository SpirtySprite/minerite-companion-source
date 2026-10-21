# Minerite Companion

Mod client Fabric pour Minecraft **26.2 ou 26.3**, avec Java **25** et Fabric Loader **0.19.5 ou plus récent**.

Minerite Companion rassemble le suivi du minage, les objectifs d’évolution, le calculateur de fabrication, le wiki intégré et les interfaces personnalisées du serveur. Il propose aussi un HUD déplaçable, des thèmes et dispositions, des boutons d’inventaire configurables, un catalogue de recettes, le zoom et un aperçu interactif des shulkers.

## Documentation

Le [guide illustré](https://spirtysprite.github.io/minerite-companion/documentation.html) présente les fonctions avec des captures réelles du client, une recherche et des étapes à suivre.

## Fonctionnalités

Consultez le [guide complet de la première version stable](FEATURES.md) : minage, recettes, wiki, menus serveur, inventaire, HUD, apparence, thèmes et raccourcis. Il explique aussi les données utilisées, les mises à jour et les limites connues.

## Installation

Téléchargez le fichier `minerite-companion-<version>+26.2.jar` ou `minerite-companion-<version>+26.3.jar` selon votre version de Minecraft depuis les [versions publiées](https://github.com/SpirtySprite/minerite-companion/releases), puis placez-le dans le dossier `mods` de votre instance Fabric. Installez également Fabric API pour la même version de Minecraft. Cosmetica est inclus sur 26.2 ; sur 26.3 il nécessite une installation séparée lorsqu’une version compatible est disponible.

Maj droite ouvre le Companion en jeu. Les réglages permettent de modifier les raccourcis, les modules, les interfaces et l’apparence.

## Mises à jour

Au lancement, le mod vérifie les versions publiées sur ce dépôt. Si une version compatible plus récente existe, il propose **Mettre à jour** ou **Plus tard**. Aucun fichier n’est téléchargé sans votre accord.

Après acceptation, le téléchargement se fait en arrière-plan. Le fichier est vérifié par SHA-256 ; un installateur Java séparé attend ensuite la fermeture de Minecraft. Il sauvegarde l’ancien mod, installe la nouvelle version et conserve la configuration. La nouvelle version sera chargée au prochain lancement. Le mod en cours d’utilisation n’est jamais remplacé à chaud.

La vérification au lancement peut être désactivée dans **Réglages → Aide et raccourcis**. Le **Mode développeur**, désactivé par défaut, ajoute les versions bêta aux mises à jour proposées. Sans ce mode, seules les versions stables sont proposées, même si une bêta est déjà installée. Les installations de développement ne sont pas modifiées.

## Notes de version

Consultez le [journal des versions](https://spirtysprite.github.io/minerite-companion/) ou ouvrez **Réglages → Aide et raccourcis → Notes de version** dans le client. Le site, le client et les notes GitHub partagent le fichier `assets/kiru/patch-notes.json`. Ajoutez-y les nouveautés, améliorations et correctifs avant de publier une version.

## Compilation

Avec un JDK 25 :

```powershell
.\gradlew.bat build
.\gradlew.bat -Pminecraft_version=26.3 build
```

Sur Linux ou macOS :

```sh
./gradlew build
```

Le mod compilé se trouve dans `build/libs/`. Le dépôt contient les sources Java, les ressources, les tests et les fichiers Gradle nécessaires. Les scripts Python de développement, installateurs locaux, journaux et fichiers générés ne sont pas publiés.

## Publier une mise à jour

Modifiez `version` dans `fabric.mod.json`, ajoutez ses notes dans `assets/kiru/patch-notes.json`, validez les changements, puis poussez une étiquette `v<version>`. Le workflow vérifie le projet, publie le JAR et déploie le journal des versions. Une version comme `v1.42.0` est stable ; `v1.42.0-beta.1` est une bêta publiée comme préversion GitHub. Le canal déclaré dans les notes doit correspondre au numéro de version. L’updater ne propose que les fichiers du dépôt officiel correspondant à Minecraft 26.2, avec une empreinte SHA-256 fournie par GitHub.

## Ressources et dépendances

Les licences et attributions des ressources et dépendances sont conservées dans `third-party/`, `THIRD_PARTY_NOTICES.txt` et `ASSET_PROVENANCE.json`. Ce projet communautaire est indépendant de l’équipe Minerite.

## Disponibilité des modules

Depuis 1.43.0-beta.1, le client consulte la politique du dépôt au démarrage puis chaque minute. Une restriction arrête le module concerné et affiche la raison dans le hub sans modifier ses réglages enregistrés. La dernière politique valide reste mémorisée hors ligne. Les versions antérieures à cette intégration ne peuvent pas être contrôlées.

Le [panneau de disponibilité](https://spirtysprite.github.io/minerite-companion/module-controls.html) explique comment utiliser le workflow **Module controls**. Seul le compte propriétaire du dépôt peut exécuter ce workflow sur main. Choisissez le module, disable ou enable, la raison, puis éventuellement des bornes de version inclusives. Aucun jeton GitHub n’est intégré au mod. Le minage doit être relancé manuellement après réactivation.

## Publication privée

Le code est conservé dans `SpirtySprite/minerite-companion-source`. Le dépôt public `SpirtySprite/minerite-companion` contient seulement les documents, fichiers distribués et workflows publics. Les anciennes adresses de l’updater restent valables.

Le workflow privé valide le client puis publie les fichiers autorisés dans le dépôt public avec une clé de déploiement limitée à ce dépôt. Une étiquette de version publie le JAR, son empreinte et les notes. Le workflow public crée la release et déploie Pages. Les politiques de modules sont administrées uniquement dans le dépôt public et ne sont jamais écrasées par une publication privée.

Les adaptations propres à chaque version se trouvent dans `versions/26.2/src` et `versions/26.3/src`. Le code commun reste dans `src`. La compilation 26.3 écrit ses fichiers dans `build/26.3`. Les versions non vérifiées sont refusées plutôt que déclarées compatibles automatiquement.
