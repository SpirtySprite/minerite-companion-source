package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;

 
public final class CompanionGuideScreen extends SettingsScreen {
    private final Screen parent;
    public CompanionGuideScreen(Screen parent){super("Guide du Companion","Retrouvez les outils, leurs réglages et les raccourcis");this.parent=parent;}
    @Override protected String backLabel(){return "Retour";}
    @Override protected String defaultStatus(){return "Survolez une ligne pour lire son aide complète";}
    @Override protected void describe(){
        group("Bien démarrer");
        action("Wiki Minerite","Fiches sourcées, recherche, mondes et favoris disponibles hors ligne",()->"Consulter",()->minecraft.gui.setScreen(new kiru.swing.wiki.WikiScreen(this)));
        info("Réglages du Companion","Depuis l’accueil, la pause ou le hub : thèmes, couleurs, disposition et préférences",()->"Interface");
        info("Ouvrir les modules","Maj droite par défaut ; modifiable dans Raccourcis",()->"Modules");
        info("Trouver un outil","Recherchez son nom ou choisissez une catégorie dans le hub",()->"Recherche");
        info("Activer un module","L’interrupteur active l’outil ; la carte ouvre ses options",()->"Interrupteur");
        info("Organiser le HUD","Modifier le HUD permet de déplacer et redimensionner les widgets",()->"Éditeur");
        info("Régler les touches","Raccourcis regroupe les touches du Companion et signale les conflits",()->"Raccourcis");
        group("Minage");
        info("Sessions","Objets obtenus, gains reçus, durée, pause et historique",()->"Minage");
        info("Gains de la session","Le suivi lit les messages de paiement reconnus du serveur",()->"Mesurés");
        info("Objectifs de pioche","Les objectifs viennent de la description de votre pioche tenue",()->"En direct");
        info("Calculateur","Choisissez une recette et épinglez la quantité à fabriquer",()->"Fabrication");
        info("Stockages connus","Ouvrez /ec et vos shulkers pour actualiser leur contenu mémorisé",()->"À actualiser");
        info("Taux de découverte","Les pourcentages sont des observations de la session, pas les taux du serveur",()->"Estimations");
        group("Personnaliser");
        info("Thèmes et disposition","Quatre thèmes, trois dispositions et un nuancier dans les réglages du Companion",()->"Interface");
        info("Préférences des modules","Nom, favoris et style de la carte ; panneaux HUD réglables séparément",()->"22 modules");
        info("Atelier de pioches","Modèle, aperçu avec votre skin, taille, position, animation et éclat",()->"Apparence");
        info("Textures des minerais","Réglez chaque minerai et son icône individuellement",()->"Apparence");
        info("Garde-robe","Le catalogue Cosmetica est inclus ; une connexion peut être nécessaire",()->"Cosmétiques");
        info("Affichage en jeu","FPS, coordonnées, aperçu d’inventaire et compteurs du serveur",()->"Affichage");
        group("Menus du serveur");
        info("Actions du serveur","Les boutons utilisent les vrais objets et actions du menu ouvert",()->"Minerite");
        info("Retrouver le menu d’origine","Dans un menu personnalisé, appuyez sur F6",()->"F6");
        info("Choisir une présentation","Ouvrez un menu du serveur, puis appuyez sur F8",()->"F8");
        info("Chercher un objet","La recherche filtre la page envoyée par le serveur",()->"Page actuelle");
        info("Achats","Le serveur vérifie les prix, les quantités et confirme les transactions",()->"Confirmation");
        group("À propos");
        info("Minerite Companion","Version installée du mod",()->kiru.swing.front.FrontTheme.version());
        info("Compatibilité","Minecraft 26.2, Fabric et Java 25",()->"Client");
        info("Réglages conservés","Les anciens fichiers kiru sont conservés pour garder vos préférences",()->"Automatique");
        info("Un affichage pose problème ?","Désactivez le module concerné pour retrouver l’affichage Minecraft",()->"Modules");
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
