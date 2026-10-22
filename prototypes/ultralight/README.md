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
