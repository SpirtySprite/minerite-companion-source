# Vector

Cette refonte cible **Minecraft 26.2 sur Fabric**, avec Java **25** et Fabric Loader **0.19.5 ou plus récent**.

Minerite Companion rassemble le suivi du minage, les objectifs d’évolution, le calculateur de fabrication, le wiki intégré et les interfaces personnalisées du serveur. Il propose aussi un HUD déplaçable, des thèmes et dispositions, des boutons d’inventaire configurables, un catalogue de recettes, le zoom et un aperçu interactif des shulkers.

## Documentation

Le [guide illustré](https://spirtysprite.github.io/minerite-companion/documentation.html) présente les fonctions avec des captures réelles du client, une recherche et des étapes à suivre.

## Fonctionnalités

Consultez le [guide complet de la première version stable](FEATURES.md) : minage, recettes, wiki, menus serveur, inventaire, HUD, apparence, thèmes et raccourcis. Il explique aussi les données utilisées, les mises à jour et les limites connues.

Le module **Calendrier de Noël** repère les hologrammes `Jour 1` à `Jour 24` chargés par le serveur, y compris derrière les murs, et mémorise leur code. Dans le menu `/noel`, la liste des 24 jours apparaît en haut à gauche ; les codes non découverts restent indiqués « À découvrir ». Les découvertes sont conservées par serveur et par année. La recherche se fait toutes les 0,1 seconde, accepte les titres décorés et les espacements élargis, et conserve les repères pendant la visite du monde après le déchargement des entités. Chaque nouveau jour découvert déclenche un titre avec son code ; plusieurs découvertes sont annoncées à la suite et les jours déjà enregistrés ne sont pas annoncés à nouveau. Le module se règle dans **Maj droite → Affichage → Calendrier de Noël**.

## Installation

Pour cette refonte, utilisez le fichier `minerite-companion-<version>+26.2.jar`, puis placez-le dans le dossier `mods` de votre instance Fabric **26.2** avec Fabric API pour la même version. Cosmetica est inclus. Les [versions publiées](https://github.com/SpirtySprite/minerite-companion/releases) restent distinctes des compilations locales de développement.

Maj droite ouvre directement le catalogue Vector : catégories, recherche, favoris, bouton Options et interrupteur indépendant pour chaque module. F10 ouvre l’éditeur du HUD.

## Interface et minage adaptatif

Les réglages commencent par **Pour commencer** : thème, lisibilité, HUD, raccourcis, minage et mises à jour. La recherche parcourt aussi les rubriques avancées. Les contrôles existants, les thèmes, les dispositions, les extensions et les configurations restent disponibles.

Dans **Minage automatique → Pour commencer**, tenez une pioche, regardez la direction souhaitée puis cliquez sur **Démarrer**. Le mode adaptatif lit les dimensions connues ou explicites de la pioche et sa portée, choisit les blocs accessibles, adapte l’allure et recherche un passage sûr en cas d’obstacle. Il suspend ses entrées pendant les interfaces ; le déplacement manuel, les dégâts, une téléportation ou une pioche presque cassée arrêtent la session. Un gabarit inconnu reste à 1 × 1 × 1 : aucune dimension n’est inventée.

Les contrôles d’origine restent dans **Commandes manuelles** et **Direction enregistrée**. Désactivez **Mode adaptatif** pour retrouver le fonctionnement manuel, y compris le maintien en arrière-plan. **Minage intelligent** reste un module indépendant ; sa nouvelle technique automatique choisit les galeries quand l’espace et la pioche le permettent, ou le parcours classique dans les autres cas.

L’éditeur du HUD conserve ses panneaux, styles, alignements et placement automatique. Il ajoute un historique local d’annulation/rétablissement : **Ctrl+Z**, **Ctrl+Maj+Z** ou **Ctrl+Y**.

## Mises à jour

Au lancement, le mod vérifie les versions publiées sur ce dépôt. Si une version compatible plus récente existe, il propose **Mettre à jour** ou **Plus tard**. Aucun fichier n’est téléchargé sans votre accord.

Après acceptation, le téléchargement se fait en arrière-plan. Le fichier est vérifié par SHA-256 ; un installateur Java séparé attend ensuite la fermeture de Minecraft. Il sauvegarde l’ancien mod, installe la nouvelle version et conserve la configuration. La nouvelle version sera chargée au prochain lancement. Le mod en cours d’utilisation n’est jamais remplacé à chaud.

La vérification au lancement peut être désactivée dans **Réglages → Aide et raccourcis**. Le **Mode développeur**, désactivé par défaut, ajoute les versions bêta aux mises à jour proposées. Sans ce mode, seules les versions stables sont proposées, même si une bêta est déjà installée. Les installations de développement ne sont pas modifiées.

## Notes de version

Consultez le [journal des versions](https://spirtysprite.github.io/minerite-companion/) ou ouvrez **Réglages → Aide et raccourcis → Notes de version** dans le client. Le site, le client et les notes GitHub partagent le fichier `assets/kiru/patch-notes.json`. Ajoutez-y les nouveautés, améliorations et correctifs avant de publier une version.

## Compilation

Avec un JDK 25 :

```powershell
.\gradlew.bat '-Pminecraft_version=26.2' build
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

## Wiki communautaire en direct

Le bouton Wiki ouvre directement https://mineritecommunity.fr/wiki/ dans le navigateur intégré lorsque le moteur web est disponible. Le site conserve sa navigation, ses images et sa recherche. La barre du Companion permet de revenir en arrière, avancer, actualiser et modifier le zoom. Le bouton Wiki hors ligne retrouve les fiches intégrées, les favoris et les liens vers le calculateur.

La page distante utilise une session séparée et ne reçoit pas la passerelle de commandes des menus du mod. Les liens quittant Minerite Community sont proposés dans le navigateur externe après confirmation. Une connexion Internet est nécessaire pour le site en direct. Le wiki intégré reste disponible si le moteur web est désactivé ou indisponible.

## Optimisation du minage

Minage intelligent utilise par défaut le balayage dolphin : la caméra oscille horizontalement et les touches de déplacement compensent la rotation pour avancer le long de la rangée. La rubrique Technique de minage règle l’amplitude, la durée d’un aller-retour et l’inclinaison. Désactiver Balayage dolphin retrouve la visée classique sur un bloc. La rotation est interpolée entre les ticks, et la cadence effective respecte la vitesse de rotation configurée.

La portée vient de l’attribut accordé au joueur par le serveur ; le balayage utilise le raycast normal sur cette portée, sans imposer une limite de cinq blocs. Les virages anticipent la vitesse de déplacement observée. Une obstruction déclenche une comparaison des passages latéraux et du retour ; un sol dangereux est vérifié en avance sur la trajectoire réelle. Si aucun passage valide n’existe, le module s’arrête. Ce mode ne recherche pas les minerais et son rendement dépend des règles du serveur et de la pioche.

Dans Marche et minage auto, le réglage Optimiser les BPS ajuste la visée dans le couloir regardé au démarrage et compare la marche au sprint sur des fenêtres de quatre secondes. Il conserve un bloc en cours de minage jusqu’à sa destruction ou sa perte de visibilité. Le débit affiché estime les destructions confirmées autour des attaques ; il ne remplace pas une statistique personnelle du serveur. Aucun délai de destruction ni cadence de paquets n’est modifié. Le rendement dépend de la pioche, de la mine et du serveur.

Le module séparé Minage intelligent suit des rangées et change de direction avant les coordonnées X et Z ±10 000. Tenez la pioche, regardez la première direction puis utilisez Démarrer dans ses réglages. Son raccourci est libre et peut être attribué dans les touches Minecraft. La marge de virage tient compte de la portée et du gabarit de la pioche. Relancez le parcours après un changement de marge ou de gabarit. Les deux modes de minage sont exclusifs et ne redémarrent pas automatiquement à la connexion.

Les gabarits reconnus dans la description de la pioche sont Minage I, 3 × 1 × 1, et Minage II, 3 × 3 × 2, dans l’ordre largeur, hauteur, profondeur. Un niveau inconnu utilise 1 × 1 × 1. Un gabarit manuel permet de renseigner des dimensions vérifiées, notamment pour Minage III. Le client ne peut pas confirmer à lui seul le comportement du serveur pour une pioche inconnue.

Le parcours ne lit aucune liste de minerais et ne dévie jamais pour en chercher. Un minerai placé dans le couloir est traité comme les autres blocs. Une obstruction persistante déclenche un changement de rangée, avec au plus quatre tentatives sans progression réelle. Une descente normale d’un bloc reste autorisée. Un vide plus profond, une zone non chargée, le déplacement manuel, un changement de monde, une téléportation ou une pioche absente ou presque cassée arrêtent le parcours. Les menus peuvent rester ouverts pendant le minage. La restriction distante du minage automatique arrête aussi ce nouveau module.
