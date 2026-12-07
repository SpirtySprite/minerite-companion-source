package kiru.swing.modules;

import kiru.swing.ui.ClientBrand;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;


public final class CompanionGuideScreen extends SettingsScreen {
    private final Screen parent;
    public CompanionGuideScreen(Screen parent){super("Guide de "+ClientBrand.name(),"Retrouvez les outils, leurs réglages et les raccourcis");this.parent=parent;}
    @Override protected String backLabel(){return "Retour";}
    @Override protected String defaultStatus(){return "Survolez une ligne pour lire son aide complète";}
    @Override protected void describe(){
        group("Bien démarrer");
        action("Wiki Minerite","Site Minerite Community en direct, avec un wiki hors ligne disponible",()->"Consulter",()->kiru.swing.wiki.WikiBrowserScreen.open(this));
        info("Réglages de "+ClientBrand.name(),"Ouvrez Réglages depuis l’accueil, la pause ou les modules pour personnaliser votre interface",()->"Interface");
        info("Ouvrir les modules","Appuyez sur Maj droite par défaut. Vous pouvez changer cette touche dans Raccourcis.",()->"Modules");
        info("Trouver un outil","Dans Modules, choisissez une catégorie. Ctrl + K permet de chercher un outil depuis les menus du client.",()->"Recherche");
        info("Activer un module","Utilisez l’interrupteur pour activer l’outil et Configurer pour ouvrir ses réglages.",()->"Interrupteur");
        info("Organiser le HUD","Modifier le HUD permet de déplacer et redimensionner les widgets",()->"Éditeur");
        info("Régler les touches","Raccourcis affiche les touches et signale les conflits.",()->"Raccourcis");
        group("Minage");
        info("Sessions","Objets obtenus, gains reçus, durée, pause et historique",()->"Minage");
        info("Gains de la session","Le suivi lit les messages de paiement reconnus du serveur",()->"Mesurés");
        info("Objectifs de pioche","Les objectifs viennent de la description de votre pioche tenue",()->"En direct");
        info("Calculateur","Choisissez une recette et épinglez la quantité à fabriquer",()->"Fabrication");
        info("Stockages connus","Ouvrez /ec et vos shulkers pour actualiser leur contenu mémorisé",()->"À actualiser");
        info("Taux de découverte","Les pourcentages sont des observations de la session, pas les taux du serveur",()->"Estimations");
        group("Personnaliser");
        info("Thèmes et disposition","Dans Réglages, choisissez votre thème, votre couleur d’accent et la disposition des modules.",()->"Interface");
        info("Préférences des modules","Ouvrez Style pour renommer un module, afficher son icône ou l’épingler en favori.",()->"Style");
        info("Atelier de pioches","Modèle, aperçu avec votre skin, taille, position, animation et éclat",()->"Apparence");
        info("Textures des minerais","Réglez chaque minerai et son icône individuellement",()->"Apparence");
        info("Garde-robe","Essayez les créations locales sur votre personnage. Le catalogue Cosmetica utilise son service en ligne.",()->"Cosmétiques");
        info("Affichage en jeu","FPS, coordonnées, aperçu d’inventaire et compteurs du serveur",()->"Affichage");
        group("Menus du serveur");
        info("Actions du serveur","Les boutons utilisent les vrais objets et actions du menu ouvert",()->"Minerite");
        info("Retrouver le menu d’origine","Dans un menu personnalisé, appuyez sur F6",()->"F6");
        info("Choisir une présentation","Ouvrez un menu du serveur, puis appuyez sur F8",()->"F8");
        info("Chercher un objet","La recherche filtre la page envoyée par le serveur",()->"Page actuelle");
        info("Achats","Le serveur vérifie les prix, les quantités et confirme les transactions",()->"Confirmation");
        group("À propos");
        info(ClientBrand.name(),"Version installée du client",()->kiru.swing.front.FrontTheme.version());
        info("Compatibilité","Version de Minecraft prévue pour cette installation Fabric",()->kiru.swing.MinecraftTarget.VERSION);
        info("Réglages conservés","Vos préférences et raccourcis sont conservés lors des mises à jour.",()->"Automatique");
        info("Un affichage pose problème ?","Désactivez le module concerné pour retrouver l’affichage Minecraft",()->"Modules");
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
