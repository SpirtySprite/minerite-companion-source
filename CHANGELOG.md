# Journal des versions

## 1.42.0 — Stable

- Correction en jeu des annonces AH rejetées à cause du marqueur temporaire `mf-gui`, en conservant les autres contrôles d’identité.
- Vérification des variantes et quantités d’ingrédients avant de proposer le remplissage d’une recette.
- Petits boutons lisibles et état du ping corrigé dans le navigateur de serveurs.
- Suppression du rechargement de ressources lancé pendant la fermeture du client, après observation d’un crash natif FreeType.
- Intégration des corrections de suivi, sauvegarde, pagination et mise à jour des bêtas précédentes.

## 1.42.0-beta.3

- Correction des gains de minage fictifs lors de la fermeture d’un inventaire et des demandes de stockage périmées.
- Réparation des historiques incomplets, réinitialisation des compteurs temporaires et sauvegarde après déconnexion.
- Pagination cohérente, reprise des pings de serveurs et résultats de fabrication vides exclus.
- Réduction des parcours d’inventaire et des recherches répétées ; sauvegardes HUD et alertes en arrière-plan.
- Délais et tailles de réponse HTTP bornés ; récupération de la dernière publication stable indépendante du nombre de bêtas.

## 1.42.0-beta.2

- Correction du plantage au démarrage provoqué par les interceptions de souris de l’aperçu des shulkers.
- Validation des cibles des mixins dans le bytecode de Minecraft à chaque build.
- Suppression des inscriptions en double dans les atlas de textures.
- Enregistrement des préférences regroupé en arrière-plan, avec sauvegarde des changements en attente à la fermeture.
- Recherche des annonces indexée, copies des réglages de pioche sans JSON et cache d’animations borné.
- Protection de la sélection AH contre les réponses de pages ignorées.

## 1.42.0-beta.1

- Mode développeur désactivé par défaut ; son activation ajoute les mises à jour bêta.
- Canaux stable et bêta dans les publications GitHub.
- Journal des versions dans le client et sur GitHub Pages, avec filtres et historique.
- Source commune pour les notes du client, du site et des publications GitHub.

## 1.41.0-rc.1

- Dépôt public avec sources Java, ressources et compilation Gradle.
- Vérification des mises à jour au lancement, avec choix Mettre à jour ou Plus tard.
- Téléchargement après accord, vérification SHA-256, sauvegarde de l’ancienne version et installation à la fermeture du jeu.
- Conservation des réglages et refus des fichiers incompatibles ou modifiés.

## 1.40.0-rc.1

- Aperçu interactif des shulkers en maintenant Maj.
- Survol des objets pour consulter leurs informations ; entrées du menu sous-jacent bloquées.
- Retour du pointeur à sa position initiale au relâchement de Maj.

## 1.39.0-rc.2

- Recherche des annonces déplacées dans la page serveur après actualisation de l’hôtel des ventes.
- Prise en compte des mises à jour de cases individuelles et des corrections de la page quittée.

## 1.39.0-rc.1

- Boutons d’inventaire déplaçables avec icône, thème, style, couleur et commande par bouton.
- Sélecteur d’icônes et profils de raccourcis indépendants.

## 1.38.0-rc.1

- Dix thèmes, huit dispositions du hub et sept styles de surface.
- Styles de HUD indépendants, dont un mode transparent avec texte seul.
