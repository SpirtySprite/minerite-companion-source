# Minerite UI Lab

Prototype local du menu principal. Les fichiers HTML, CSS et JavaScript sont rendus par Ultralight, puis leur surface est affichée dans Minecraft. Le panorama reste rendu par Minecraft. Les boutons ouvrent les vrais écrans du jeu et du Companion.

Ce prototype Windows x64 utilise le SDK officiel gratuit Ultralight 1.4.0 et l’API C via Java 25 Foreign Function and Memory. Il n’utilise pas les fichiers de Lunar. Il emploie le rendu logiciel et copie les pixels modifiés vers une texture Minecraft. Il permet d’évaluer la netteté et les interactions ; il ne démontre pas les performances d’une intégration GPU finale.

Les scripts Gradle du prototype ne sont appliqués qu’avec `-PultralightPrototype`. Le JAR normal du Companion, les SDK publics et les téléchargements publiés ne contiennent ni ce prototype ni les bibliothèques Ultralight.

## Préparation

Télécharger le SDK gratuit Windows x64 version 1.4.0 depuis l’API officielle :

`https://ultralig.ht/api/v1/sdk/download?platform=windows-x64&version=1.4.0&format=json`

Extraire le SDK dans `build/ultralight-prototype/sdk/`. Ce dossier doit contenir `bin/Ultralight.dll`, `bin/AppCore.dll`, `bin/WebCore.dll`, `bin/UltralightCore.dll` et `resources/`. Conserver les licences et notices fournies avec le SDK. Les binaires sont téléchargés séparément, jamais repris d’un autre client.

Archive utilisée pour la vérification locale : `ultralight-free-sdk-1.4.0-win-x64.7z`, SHA-256 `136d5d166da07b2029d915cc3c809288e56dd0bce0f0e54c5102f3ed16ce385a`. Cette empreinte a été calculée sur le téléchargement officiel ; les métadonnées de cet ancien SDK ne fournissent pas de somme de contrôle.

La licence du SDK est propriétaire, distincte du code du prototype. Consulter le dossier `license/` du SDK avant toute redistribution. Aucune licence payante n’a été achetée. Les éditions actuelles et leurs limites sont décrites sur https://ultralig.ht/pricing.

## Lancement

Depuis la racine du projet, avec Java 25 :

```
gradlew.bat -PultralightPrototype runClient
gradlew.bat -PultralightPrototype -PuiLabSmoke runClient
gradlew.bat -Pminecraft_version=26.3 -PultralightPrototype -PuiLabSmoke runClient
```

Le premier lancement permet une exploration manuelle. Le menu s’ouvre après le chargement des ressources. Échap revient au menu habituel ; F10 permet de rouvrir le prototype en jeu. Le module « Interface expérimentale » possède aussi une action pour l’ouvrir. Désactiver ce module ferme son écran.

Les essais automatiques vérifient le passage vers les écrans multijoueur, modules et options, les retours au prototype et le clavier. Ils enregistrent une capture et des mesures dans `build/ultralight-prototype/`, puis ferment l’instance de développement. Le JAR temporaire `run/mods/minerite-ui-lab.jar` est retiré à la fin du lancement Gradle. Le profil Modrinth personnel n’est pas modifié.

La page embarquée n’accède à aucun site distant. Sa politique de contenu interdit les ressources réseau. Le pont transmet seulement des identifiants d’actions prédéfinis, sans accès JavaScript général aux classes Java. Les fontes et le logo proviennent des ressources existantes du Companion.

## Résultats locaux du 22 octobre 2026

Les lancements Minecraft 26.2 et 26.3 vérifient les vrais changements d’écran, le clavier, les clics souris, les retours et la restauration des textures. Le contrôle natif séparé vérifie aussi le redimensionnement et les fontes.

Mesures de la seule mise à jour du pont UI, dans une fenêtre 1 600 × 900 sur cette machine : médiane 0,28 ms et 95e percentile 8,66 ms pour 26.2 ; médiane 0,27 ms et 95e percentile 9,59 ms pour 26.3. Les échantillons incluent les retours et les survols, mais ne représentent ni le temps total d’une image Minecraft ni un comparatif GPU. Le chargement initial des fontes et le premier rendu sont exclus de cette mesure. Le rendu logiciel doit rester expérimental avant d’étendre cette interface à tous les menus ou au HUD permanent.


## Migration partagée de l’interface

Le moteur commun se trouve dans `src/kiru/swing/web`. Il utilise une seule vue native, un document local embarqué et une texture réutilisée. Les modèles de données et les actions restent fournis par les écrans existants. Les textes injectés dans la page sont échappés ; les événements ne transportent que des identifiants et des valeurs. Aucun site distant n’est chargé.

```
gradlew.bat -PultralightPrototype -PwebUi runClient
gradlew.bat -PultralightPrototype -PwebUi -PuiLabSmoke runClient
gradlew.bat -Pminecraft_version=26.3 -PultralightPrototype -PwebUi -PuiLabSmoke runClient
```

Depuis 1.46.1-major-beta.1, le runtime Windows x64 est inclus dans le JAR, avec ses licences, et extrait dans le dossier de configuration après vérification des empreintes. L’interface haute résolution est active par défaut sur cette plateforme. Le réglage « Interface haute résolution » permet de revenir aux menus natifs. `-Dcompanion.web.disabled=true` permet également de désactiver ce rendu au lancement. Les autres plateformes conservent le rendu natif. `companion.web.sdk` reste disponible pour tester un SDK local.

Les adaptateurs couvrent l’accueil, la pause, les serveurs, le hub, les écrans héritant de SettingsScreen, le wiki, le calculateur, les thèmes, les dispositions, la configuration initiale, le nuancier, les notes de version et la mise à jour. Les extensions utilisant SettingsScreen bénéficient du même rendu. Les commandes et les actions des modules restent celles des écrans natifs, avec les contrôles de désactivation administrative.

Le hub utilise des symboles vectoriels distincts et colorés hors monde. En jeu, il conserve les objets natifs ; le wiki conserve son dessinateur d’icônes, ses badges de prestige et les modèles du pack. Les glyphes du pack ne sont pas remplacés par une police Web.

La migration n’est pas terminée : les inventaires, le navigateur de recettes latéral, les menus serveur dont l’AH, l’éditeur de HUD, le HUD permanent, l’atelier avec aperçu 3D et quelques écrans spécialisés utilisent encore leur rendu antérieur. Leur migration doit garder les interactions de slots, les infobulles et les modèles Minecraft.

Le scénario Minecraft vérifie les vrais clics et la saisie via les méthodes d’entrée des écrans, le filtrage, les toggles, les sliders, les retours, les catégories du wiki, les galeries, le calculateur, la configuration initiale et le nuancier. Les captures `web-*.png` et les journaux `web-smoke-*.log` sont produits dans `build/ultralight-prototype`. Le menu de pause est raccordé, mais nécessite encore une vérification en monde. Les mesures du prototype initial ne constituent pas une mesure de cette nouvelle interface complète. Le rendu reste logiciel.

Le scénario `-PultralightPrototype -PbundledUi -PuiLabSmoke runClient` vérifie le runtime embarqué sans chemin SDK externe ni option supplémentaire d’accès natif.
