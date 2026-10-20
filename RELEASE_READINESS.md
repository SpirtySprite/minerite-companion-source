# Validation de la version stable 1.42.0

Validation effectuée le 20 octobre 2026 sur Minecraft 26.2, Fabric, avec le profil Modrinth existant et le pack Minerite. Publication stable autorisée sur la base des contrôles ci-dessous ; cette validation ne garantit pas l’absence de tout défaut.

## Contrôles automatisés

Le build complet passe ses 24 programmes de vérification : fabrication, pagination, identités AH, données natives des shulkers, dispositions, préférences, atlas et installation différée des mises à jour. Les 125 sélecteurs d’injection et 26 appels redirigés sont comparés au bytecode de Minecraft 26.2.

Les tests supplémentaires de disponibilité des recettes passent : variantes personnalisées, identifiants Nexo, objets renommés, quantités, piles réparties et choix d’ingrédients qui se recoupent. Une même pile ne peut pas être comptée deux fois.

## Contrôles en jeu

- Démarrage, menu principal, navigateur, menu Échap, modules et réglages ouverts sans plantage. Petits boutons lisibles et ping terminé (16 à 17 ms observées).
- Connexion au lobby, transfert par le PNJ, reconnexion et HUD présent avec la pioche en main. Disposition enregistrée adaptée au plein écran 1920 × 1080.
- Inventaire et coffre de l’Ender personnalisé ouverts puis fermés avec E. Appui sur Tab sans plantage.
- AH : trois pages serveur chargées en arrière-plan, recherche par rareté en glyphe, annonce d’une autre page ouvrant la confirmation avec le bon objet, vendeur et prix (2 700 000). Annuler revient à l’AH. Aucun achat effectué.
- Fabrication sur le candidat final : recherche « primordial », sélection et ingrédients fantômes. Le remplissage est correctement désactivé avec « Vous n’avez pas tous les ingrédients » lorsque les variantes requises sont absentes, malgré les autres fragments présents.
- Fermeture normale du candidat final : processus terminé, dernière étape « Stopping! », aucun nouveau rechargement de pack ni rapport de crash natif.

## Correctifs issus des essais

Le marqueur UUID temporaire `mf-gui` faisait rejeter les annonces AH après changement de menu. Seuls ce marqueur valide et le compte à rebours sont exclus de la comparaison ; les autres métadonnées restent contrôlées.

La disponibilité native des recettes confondait des variantes partageant le même type de base. Le nouveau contrôle utilise les variantes affichées et leurs quantités, avec un résultat réutilisé pendant le tick courant.

Un crash FreeType a été observé pendant le rechargement déclenché par la déconnexion à l’arrêt. Le client évite désormais de lancer un nouveau rechargement une fois sa fermeture commencée. Deux arrêts avec ce garde-fou se sont terminés sans nouveau rapport de crash. Tous les cas d’arrêt pendant un rechargement déjà en cours ne sont pas validés.

## Limites et suivi

La fabrication maximale, l’inventaire plein et l’installation différée des mises à jour disposent de contrôles automatisés, sans validation complète sur le serveur réel. Les achats, les annonces réellement vendues pendant la sélection et le maintien prolongé de Maj dans l’aperçu interactif des shulkers restent à vérifier manuellement. Ces scénarios ne sont pas présentés comme validés en jeu.

Le HUD enregistré peut se chevaucher dans la petite fenêtre de 856 × 512 pixels. L’ancien pack local « Kiru Pack for Minerite » déclare des textures communes aux atlas des blocs et objets ; un rejet de signature de texture Cosmetica concernant un joueur a également été observé. Ces points restent des limites connues de cette configuration.

Les réglages de déplacement temporairement modifiés pendant les essais sont rétablis après fermeture. Le mode fenêtré initial est conservé. Le JAR publié sera vérifié par SHA-256 avant installation dans le profil Modrinth.
