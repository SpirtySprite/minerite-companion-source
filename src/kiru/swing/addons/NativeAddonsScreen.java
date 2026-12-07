package kiru.swing.addons;

import kiru.swing.ui.ClientBrand;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class NativeAddonsScreen extends SettingsScreen {
    private final Screen parent;private final boolean updates;private String search="",category="Toutes";private long revision=AddonManager.revision;
    public NativeAddonsScreen(Screen parent,boolean updates){super(updates?"Mises à jour des extensions":"Extensions Java",updates?"Versions approuvées · installation à la fermeture du jeu":"Catalogue communautaire · redémarrage requis");this.parent=parent;this.updates=updates;initialGroup(1);}
    @Override protected String backLabel(){return updates?"Plus tard":"Retour";}
    @Override protected String defaultStatus(){return NativeAddonManager.status;}
    @Override public void tick(){if(revision!=AddonManager.revision){revision=AddonManager.revision;rebuildWidgets();}}
    @Override protected void describe(){
        group("Filtres");
        if(!AddonManager.allowed())info("Extensions indisponibles",kiru.swing.modules.RemoteModules.reason("addons"),()->"Désactivées");
        if(NativeAddonManager.coreUpdateBusy())info("Mise à jour de "+ClientBrand.name()+" en préparation","Terminez cette mise à jour avant d’installer une extension Java",()->"Redémarrage requis");
        field("Recherche","Nom, auteur ou description",()->search,value->search=value);
        action("Catégorie","Modules, HUD, thèmes ou dispositions",()->category,()->{var values=java.util.List.of("Toutes","Modules","HUD","Thèmes","Dispositions");category=values.get((values.indexOf(category)+1)%values.size());});
        action("Afficher les résultats","Appliquer la recherche et les filtres",()->"Rechercher",()->initialGroup(1));
        group(updates?"Nouvelles versions":"Catalogue approuvé");
        int visible=0;
        for(var entry:updates?NativeAddonManager.updates():NativeAddonManager.available()){
            String kind=switch(entry.category()){case "hud"->"HUD";case "theme"->"Thèmes";case "layout"->"Dispositions";default->"Modules";};
            if(!category.equals("Toutes")&&!category.equals(kind)||!kiru.swing.modules.ModuleCatalog.matches(search,entry.name(),entry.author(),entry.description()))continue;
            visible++;action(entry.name(),entry.description()+" · "+entry.author()+" · "+entry.version(),()->NativeAddonManager.action(entry),()->minecraft.gui.setScreen(new Review(this,entry)));
        }
        if(visible==0)info("Aucune extension ne correspond",NativeAddonManager.checking()?"Chargement du catalogue…":"Essayez un autre filtre ou actualisez le catalogue",()->"Minecraft "+kiru.swing.MinecraftTarget.VERSION);
        action("Actualiser","Vérifier les nouvelles versions et les retraits",()->NativeAddonManager.checking()?"En cours…":"Actualiser",NativeAddonManager::refresh);
        group("Installations préparées");
        for(var job:NativeAddonManager.jobs()){
            info(job.entry.name(),job.message,()->job.entry.version());
            if(job.state==NativeAddonManager.State.READY||job.state==NativeAddonManager.State.DOWNLOADING)action("Annuler "+job.entry.name(),"Conserver la version actuelle au prochain lancement",()->"Annuler",()->NativeAddonManager.cancel(job.entry.id()));
        }
        action("Catalogue sur le site","Captures, installation et historique des versions",()->"Ouvrir",()->net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this,java.net.URI.create("https://plugins.voidwake.fr/minerite-companion/community"),true));
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    private static final class Review extends SettingsScreen {
        private final Screen parent;private final NativeAddonCatalogue.Entry entry;private long revision=AddonManager.revision;
        Review(Screen parent,NativeAddonCatalogue.Entry entry){super(entry.name(),entry.author()+" · "+entry.version());this.parent=parent;this.entry=entry;}
        @Override protected String backLabel(){return "Retour";}
        @Override public void tick(){if(revision!=AddonManager.revision){revision=AddonManager.revision;rebuildWidgets();}}
        @Override protected void describe(){
            group("Cette extension");info(entry.name(),entry.description(),()->entry.version());
            info("Java natif","Cette extension s’exécute comme un mod Fabric, avec accès au client, aux fichiers et au réseau",()->"Version approuvée");
            info("Installation","Le JAR sera installé après la fermeture du jeu et chargé au prochain lancement",()->"Redémarrage requis");
            var installed=NativeAddonManager.installedVersion(entry.id());if(installed!=null)info("Version actuellement installée",installed,()->entry.id());
            if(NativeAddonManager.conflict(entry))info("Identifiant déjà utilisé","Un autre mod installé utilise cet identifiant Fabric ; il ne sera pas remplacé",()->"Installation bloquée");
            if(!entry.changelog().isBlank())info("Notes de version",entry.changelog(),()->entry.version());
            group("Compatibilité");
            for(var dependency:entry.dependencies().entrySet())info(dependency.getKey(),String.join(" ou ",dependency.getValue()),()->"Requis");
            info("Fichier vérifié",entry.sha256(),()->Math.round(entry.size()/1024.0)+" Kio");
            var job=NativeAddonManager.job(entry.id());if(job!=null)info("État",job.message,()->NativeAddonManager.action(entry));
            if(AddonManager.allowed()&&!NativeAddonManager.coreUpdateBusy()&&NativeAddonManager.compatible(entry)&&NativeAddonManager.newer(entry)&&(job==null||job.state==NativeAddonManager.State.FAILED||job.state==NativeAddonManager.State.CANCELLED))action("Confirmer l’installation",NativeAddonManager.installedVersion(entry.id())==null?"Ajouter cette extension au prochain lancement":"Remplacer sa version actuelle après la fermeture du jeu",()->"Télécharger",()->NativeAddonManager.queue(entry));
            if(job!=null&&(job.state==NativeAddonManager.State.READY||job.state==NativeAddonManager.State.DOWNLOADING))action("Annuler l’installation","Conserver la version actuelle",()->"Annuler",()->NativeAddonManager.cancel(entry.id()));
            if(!NativeAddonManager.compatible(entry))info("Dépendances non satisfaites","Vérifiez les versions requises de Minecraft, du client, de Fabric et des autres dépendances.",()->"Installation indisponible");
            action("Voir la fiche complète","Captures, instructions et historique",()->"Site web",()->net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this,entry.page(),true));
        }
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
}
