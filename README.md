# Vector

Cette refonte cible **Minecraft 26.2 sur Fabric**, avec Java **25** et Fabric Loader **0.19.5 ou plus récent**.

Minerite Companion rassemble le suivi du minage, les objectifs d’évolution, le calculateur de fabrication, le wiki intégré et les interfaces personnalisées du serveur. Il propose aussi un HUD déplaçable, des thèmes et dispositions, des boutons d’inventaire configurables, un catalogue de recettes, le zoom et un aperçu interactif des shulkers.

## Documentation

Le [guide illustré](https://spirtysprite.github.io/minerite-companion/documentation.html) présente les fonctions avec des captures réelles du client, une recherche et des étapes à suivre.

## Fonctionnalités

### TNT discrète

Activez **Modules → Affichage → TNT discrète**. Les options permettent de masquer séparément le nuage, les débris, la fumée et le flash blanc ou de couper le bruit de l’explosion et de la mèche. Les filtres d’explosion génériques concernent aussi les autres sources qui utilisent ces effets, comme les creepers. Les sons personnalisés du serveur restent audibles.

### Atlas radar et bordures

Dans **Modules → Affichage**, activez **Atlas radar** pour afficher la mini-carte. **K** ouvre aussi la grande carte seule. La molette règle le zoom, le glisser déplace la vue et Espace revient au joueur. Un clic cadre un chunk et agrandit le texte du radar directement sur la carte. Le nord est en haut. Le relief suit par défaut les blocs chargés de Y + 1 à Y − 16. Activez **Surface** pour voir les toits. Réduisez **Portée** pour agrandir les inscriptions sur la mini-carte.

Les boutons **Altitude / Surface**, **Grille** et **Radar** contrôlent les couches. Le clic droit fixe un repère temporaire dans le monde actuel. Cliquez sur **Repère** pour le cadrer ou sur sa croix pour le supprimer. La distance est horizontale. Les textures viennent des modèles du pack actif, avec une couleur de secours pour les modèles sans texture lisible.

Utilisez le radar du serveur normalement. Chaque chunk scanné porte les lignes du dernier relevé complet avec les badges de rareté et les quantités. Les résultats restent associés au chunk entier et ne dépendent pas de la hauteur affichée. Un nouveau relevé remplace le précédent. Les 2 048 derniers relevés et le terrain exploré sont conservés entre les connexions jusqu’à **6 h du matin, heure de Paris**. La carte repart de zéro à cette heure ou dès la prochaine connexion. Les fichiers sont stockés dans `vector-atlas-v1` dans le dossier du jeu, séparément par joueur, serveur ou sauvegarde locale et dimension.

La carte enregistre le terrain lorsque la mini-carte ou la grande carte est ouverte. Chaque chunk conserve une vue de surface et la dernière vue en altitude effectivement cartographiée. **F** ou **Explorer** centre la vue sur les zones enregistrées de la couche choisie, dans la limite de 4 096 blocs de large. Déplacez la carte pour voir les zones plus éloignées. Les zones non cartographiées restent vides. Les vues d’ensemble utilisent des aperçus, puis la carte recharge le détail des chunks à partir du disque lorsque vous zoomez.

**G** bascule les bordures natives de Minecraft. Les deux touches sont modifiables depuis leurs modules.

### Pet Studio

Dans **Modules → Apparence → Pet Studio**, isolez-vous avec votre Cubee équipé, puis choisissez **Associer mon Cubee**. L’association utilise les identifiants des éléments visibles du modèle. Elle ne vérifie pas le propriétaire sur le serveur. Elle nécessite un seul groupe identifiable à six blocs et aucun autre joueur à moins de douze blocs. **Apparence** parcourt les huit modèles locaux. **Retirer l’association** restitue immédiatement le modèle du serveur. Répétez l’association si le serveur recrée le compagnon.

### Aura de coffres

Sortez les clés de vos shulkers et gardez de la place pour les récompenses. Placez-vous à portée des coffres, puis choisissez **Modules → Commandes → Aura de coffres → Démarrer**. Déplacez-vous pour arrêter. Chaque type de coffre attend au moins cinq secondes avant la prochaine ouverture. Le réglage **Animation** permet de prolonger ce délai jusqu’à vingt secondes.

Si un coffre affiche **À associer**, définissez un **Raccourci**, prenez la clé correspondante en main, visez le coffre et utilisez **Accroupi + raccourci**. Répétez ce geste pour chaque coffre sans hologramme. Les coffres de même type partagent le délai et sont utilisés à tour de rôle. Les associations durent jusqu’au changement de monde.

Relâchez la touche d’accroupissement, puis appuyez brièvement sur le raccourci seul. L’ouverture attend que vous relâchiez les commandes pendant trois ticks, avec une limite de cinq secondes à 20 ticks par seconde. En cas d’arrêt, consultez **État** dans les réglages du module.

Le HUD conserve les gains du profil entre les sessions et affiche sept lignes à la fois. Il compte aussi les objets ramassés pendant les ouvertures. Retrouvez la liste complète dans **Butin des coffres**. Utilisez **Effacer le butin → Confirmer** pour remettre les compteurs à zéro sans toucher aux objets.

### Remplacement de texte

Dans **Modules → Apparence → Remplacement de texte**, saisissez le texte à chercher et son remplacement, puis choisissez **Ajouter**. La première règle active le module. **Modifier** permet de changer ou de supprimer une règle. Laissez le remplacement vide pour masquer le texte.

Par exemple, remplacez `Alex` par `&z&lVector&r &7★` pour afficher Vector en gras avec un arc-en-ciel animé suivi d’une étoile grise. Les couleurs `&0` à `&f` et `&r` arrêtent l’animation. Utilisez `&&` pour afficher une esperluette littérale.

La recherche respecte les majuscules et remplace toutes les occurrences dans le même texte affiché. La règle la plus longue l’emporte si plusieurs règles commencent au même endroit. Les résultats ne sont pas remplacés une deuxième fois. Le serveur reçoit toujours les messages et commandes d’origine. Une image ou un texte réparti entre plusieurs lignes de tchat ou éléments d’interface peut rester inchangé.

Pour modifier un glyphe, ouvrez **Glyphe Minerite → Parcourir**. La barre de recherche accepte un nom, un chemin ou un code Unicode. Par exemple, `A614` sélectionne le badge de Noël sans toucher au mot NOEL ni aux barres de progression. Choisissez le résultat, remplissez **Remplacer par** puis cliquez sur **Ajouter**. La liste présente 40 résultats par page dans Ultralight.

Le mode **Automatique** associe les raretés à des polices pixelisées recréées. Elles utilisent des majuscules sans accents. Les icônes sans police associée utilisent le texte Minecraft par défaut. Choisissez **Police du badge** pour forcer un autre style. Pour conserver la casse, utilisez **Minecraft**. Les images des badges ne sont pas des polices éditables, donc le nouveau lettrage peut différer du dessin original.

### Collecte en tunnel

Dans **Modules → Minage → Collecte en tunnel**, ouvrez **Minerais ciblés** et sélectionnez les minerais à extraire. Le bouton **Ajouter mes alertes** copie vos choix actuels sans modifier vos alertes. Les deux listes restent indépendantes. Le rayon de recherche se règle entre 4 et 16 blocs autour de votre axe de départ. La portée de la pioche est celle indiquée par Minecraft.

Décollez avec `/fly`, tenez la pioche en main et regardez le long d’une galerie droite, dans une direction cardinale. Relâchez les touches de déplacement puis utilisez **Démarrer** ou le raccourci de votre choix. Le module vole vers les minerais visibles, vérifie le bloc sous le viseur et attend la confirmation du serveur. Les effets de zone de votre pioche peuvent aussi casser des blocs voisins. Seules les cibles confirmées entrent dans le bilan.

Le mode **Grappin** utilise le clic droit de la pioche. Réglez sa portée entre 3 et 32 blocs selon la capacité du serveur. La valeur initiale est de 15 blocs. Deux lancers sont espacés d’au moins 0,5 seconde. À moins d’un bloc du minerai, la pioche prend le relais au clic gauche, même pendant la recharge du grappin.

Si un minerai résiste, la collecte passe aux autres cibles et peut réessayer tant que le minerai reste à proximité. Le compteur **À vérifier** indique les cibles mises de côté ou sans confirmation. Face à un obstacle, le module cherche un passage sur les côtés, au-dessus ou en dessous. Il peut encore s’arrêter si aucun passage ni aucune cible accessible ne reste.

La collecte continue en arrière-plan, dans le tchat et dans les menus. Le bouton **Arrêter** ou le raccourci permet de reprendre la main. En jeu, une touche de déplacement, un clic manuel, un changement de monde ou la perte du vol l’arrête.

Consultez le [guide complet de la première version stable](FEATURES.md) : minage, recettes, wiki, menus serveur, inventaire, HUD, apparence, thèmes et raccourcis. Il explique aussi les données utilisées, les mises à jour et les limites connues.

Le module **Calendrier de Noël** repère les hologrammes `Jour 1` à `Jour 24` chargés par le serveur, y compris derrière les murs, et mémorise leur code. Dans le menu `/noel`, la liste des 24 jours apparaît en haut à gauche ; les codes non découverts restent indiqués « À découvrir ». Les découvertes sont conservées par serveur et par année. La recherche se fait toutes les 0,1 seconde, accepte les titres décorés et les espacements élargis, et conserve les repères pendant la visite du monde après le déchargement des entités. Chaque nouveau jour découvert déclenche un titre avec son code ; plusieurs découvertes sont annoncées à la suite et les jours déjà enregistrés ne sont pas annoncés à nouveau. Le module se règle dans **Maj droite → Affichage → Calendrier de Noël**.

## Installation

Pour cette refonte, utilisez le fichier `minerite-companion-<version>+26.2.jar`, puis placez-le dans le dossier `mods` de votre instance Fabric **26.2** avec Fabric API pour la même version. Les [versions publiées](https://github.com/SpirtySprite/minerite-companion/releases) restent distinctes des compilations locales de développement.

Maj droite ouvre le menu Vector en jeu. Cliquez sur Modules pour parcourir le catalogue ou déplacez directement les éléments du HUD. F10 ouvre l’éditeur du HUD.

## Interface et minage adaptatif

Les réglages commencent par **Pour commencer** : thème, lisibilité, HUD, raccourcis, minage et mises à jour. La recherche parcourt aussi les rubriques avancées. Les contrôles existants, les thèmes, les dispositions, les extensions et les configurations restent disponibles.

Dans **Modules → Minage → Minage automatique**, tenez la pioche voulue et visez la rangée à creuser. Cliquez sur **Démarrer le minage** ou appuyez sur **J** en jeu si le raccourci est activé. Appuyez à nouveau sur cette touche pour arrêter. Le minage continue pendant que vous consultez un menu.

Le pilote regarde devant lui à hauteur des pieds et de la tête. Il franchit les petits espaces créés par la pioche et contrôle jusqu’à trois rangées de chaque côté lorsqu’une galerie est vide. Un demi-tour exige des blocs à miner sur le trajet du retour. Si aucune rangée ne convient, le pilote interrompt le mouvement et réessaie tous les dix ticks.

Ouvrez **Cosmétiques** depuis le menu principal ou le menu de pause. Vous pouvez essayer et équiper les accessoires de Vector, puis utiliser la roue dentée pour régler leur taille et leurs animations. Votre tenue reste locale.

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

## Minage en galeries

Le module se centre sur la colonne visée. Il suit une rangée et laisse deux colonnes de roche entre les galeries au changement de direction. Il utilise la portée accordée par le serveur.

La description de la pioche peut indiquer les dimensions de la coupe. Minage I correspond à 3 × 1 × 1 blocs et Minage II à 3 × 3 × 2 blocs, dans l’ordre largeur, hauteur, profondeur. Sans indication reconnue, le module commence à 1 × 1 × 1 et ajuste la coupe selon les blocs que le serveur confirme avoir retirés.
