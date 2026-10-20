package kiru.swing.menus;

import kiru.swing.hud.SettingsScreen;
import kiru.swing.modules.ModuleSettings;

public final class ServerMenuSettingsScreen extends SettingsScreen {
    public ServerMenuSettingsScreen(){super("Menus du serveur","Choisissez les interfaces à remplacer sur Minerite");}
    @Override protected void describe(){
        var s=ServerMenus.settings();group("Général");
        toggle("Menus personnalisés","Active les présentations du Companion sur Minerite",()->s.enabled,()->{s.enabled=!s.enabled;ModuleSettings.save();});
        info("Menu d’origine","F6 rétablit le menu Minecraft pour cette ouverture",()->"F6");
        info("Présentation manuelle","Ouvrez un menu du serveur puis appuyez sur F8",()->"F8");
        group("Minage");
        toggle("Choix du serveur","Cartes des destinations et actions de navigation",()->s.servers,()->{s.servers=!s.servers;ModuleSettings.save();});
        toggle("Index des minerais","Catégories, minerais et détails des objets du serveur",()->s.ores,()->{s.ores=!s.ores;ModuleSettings.save();});
        toggle("Améliorations","Une action par amélioration ; réapplication des statistiques séparée",()->s.upgrades,()->{s.upgrades=!s.upgrades;ModuleSettings.save();});
        toggle("Prestiges","Conditions et passage au prestige suivant",()->s.prestige,()->{s.prestige=!s.prestige;ModuleSettings.save();});
        group("Commerce");
        toggle("Boutique","Catalogue avec recherche et détails des produits",()->s.shop,()->{s.shop=!s.shop;ModuleSettings.save();});
        toggle("Hôtel des ventes","Annonces, prix et commandes du serveur",()->s.auctions,()->{s.auctions=!s.auctions;ModuleSettings.save();});
        toggle("Mes annonces","Gestion de vos objets en vente",()->s.myAuctions,()->{s.myAuctions=!s.myAuctions;ModuleSettings.save();});
        toggle("Achats et confirmations","Produit, quantité et boutons de confirmation",()->s.purchases,()->{s.purchases=!s.purchases;ModuleSettings.save();});
        toggle("Classement des fortunes","Joueurs et soldes envoyés par le serveur",()->s.baltop,()->{s.baltop=!s.baltop;ModuleSettings.save();});
        group("Vente et stockage");
        toggle("Vente","Vendre avec les cases et les actions habituelles du serveur",()->s.sell,()->{s.sell=!s.sell;ModuleSettings.save();});
        toggle("Vente automatique","Réglage de chaque type d’objet",()->s.autosell,()->{s.autosell=!s.autosell;ModuleSettings.save();});
        toggle("Coffre de l’Ender","Stockage avec les déplacements d’objets habituels",()->s.enderChest,()->{s.enderChest=!s.enderChest;ModuleSettings.save();});
        toggle("Table de fabrication","Grille et recettes de fabrication connues du client",()->s.crafting,()->{s.crafting=!s.crafting;ModuleSettings.save();});
        group("Reconnaissance");
        info("Présentations enregistrées","Associations manuelles créées avec F8",()->Integer.toString(s.bindings.size()));
        action("Effacer les associations","Les menus seront à nouveau reconnus automatiquement",()->"Effacer",()->{s.bindings.clear();ModuleSettings.save();message="Associations de menus effacées";});
    }
}
