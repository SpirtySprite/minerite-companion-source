# Minerite Companion

Mod client Fabric pour Minecraft **26.2**, avec Java **25** et Fabric Loader **0.19.0 ou plus récent**.

Minerite Companion rassemble le suivi du minage, les objectifs d’évolution, le calculateur de fabrication, le wiki intégré et les interfaces personnalisées du serveur. Il propose aussi un HUD déplaçable, des thèmes et dispositions, des boutons d’inventaire configurables, un catalogue de recettes, le zoom et un aperçu interactif des shulkers.

## Installation

Téléchargez le fichier `minerite-companion-<version>+26.2.jar` depuis les [versions publiées](https://github.com/SpirtySprite/minerite-companion/releases), puis placez-le dans le dossier `mods` de votre instance Fabric. Installez également Fabric API pour Minecraft 26.2. Cosmetica est inclus dans le mod.

Maj droite ouvre le Companion en jeu. Les réglages permettent de modifier les raccourcis, les modules, les interfaces et l’apparence.

## Mises à jour

Au lancement, le mod vérifie les versions publiées sur ce dépôt. Si une version compatible plus récente existe, il propose **Mettre à jour** ou **Plus tard**. Aucun fichier n’est téléchargé sans votre accord.

Après acceptation, le téléchargement se fait en arrière-plan. Le fichier est vérifié par SHA-256 ; un installateur Java séparé attend ensuite la fermeture de Minecraft. Il sauvegarde l’ancien mod, installe la nouvelle version et conserve la configuration. La nouvelle version sera chargée au prochain lancement. Le mod en cours d’utilisation n’est jamais remplacé à chaud.

La vérification au lancement peut être désactivée dans **Réglages → Aide et raccourcis**. Les versions stables restent sur le canal stable ; les versions de test peuvent recevoir les versions de test suivantes. Les installations de développement ne sont pas modifiées.

## Compilation

Avec un JDK 25 :

```powershell
.\gradlew.bat build
```

Sur Linux ou macOS :

```sh
./gradlew build
```

Le mod compilé se trouve dans `build/libs/`. Le dépôt contient les sources Java, les ressources, les tests et les fichiers Gradle nécessaires. Les scripts Python de développement, installateurs locaux, journaux et fichiers générés ne sont pas publiés.

## Publier une mise à jour

Modifiez `version` dans `fabric.mod.json`, validez les changements, puis poussez une étiquette `v<version>`. Le workflow vérifie le projet et publie le JAR dans une version GitHub. Utilisez par exemple `v1.41.0-rc.2` pour une version de test. L’updater ne propose que les fichiers du dépôt officiel correspondant à Minecraft 26.2, avec une empreinte SHA-256 fournie par GitHub.

## Ressources et dépendances

Les licences et attributions des ressources et dépendances sont conservées dans `third-party/`, `THIRD_PARTY_NOTICES.txt` et `ASSET_PROVENANCE.json`. Ce projet communautaire est indépendant de l’équipe Minerite.
