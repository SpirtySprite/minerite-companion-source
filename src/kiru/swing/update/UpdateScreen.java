package kiru.swing.update;

import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class UpdateScreen extends Screen {
    private final Screen parent;private FlatButton accept,back;private int x,y,w;
    public UpdateScreen(Screen parent){super(Component.literal("Mise à jour du Companion"));this.parent=parent;}
    @Override protected void init(){
        w=Math.min(420,width-24);x=(width-w)/2;y=(height-202)/2;
        accept=addRenderableWidget(new FlatButton(x+16,y+168,(w-38)/2,"Mettre à jour",AutoUpdater::accept));
        back=addRenderableWidget(new FlatButton(x+22+(w-38)/2,y+168,(w-38)/2,"Plus tard",this::onClose));
        addRenderableWidget(new FlatButton(x+w-122,y+74,106,"Notes de version",()->minecraft.gui.setScreen(new PatchNotesScreen(this))));
        kiru.swing.web.WebUi.attach(this,this::webModel,(id,value)->{switch(id){case "accept"->{if(AutoUpdater.state()==AutoUpdater.State.AVAILABLE&&!kiru.swing.addons.NativeAddonManager.busyOrPending())AutoUpdater.accept();}case "notes"->minecraft.gui.setScreen(new PatchNotesScreen(this));case "back"->onClose();default->{}}});
    }
    private com.google.gson.JsonObject webModel(){
        var state=AutoUpdater.state();String caption=switch(state){case AVAILABLE->"Une mise à jour est disponible";case DOWNLOADING->"Téléchargement en cours…";case READY->"Prête à être installée";case CURRENT->"Votre version est à jour";case FAILED->"Vérification indisponible";case DEVELOPMENT->"Version de développement";default->"Recherche de mises à jour…";};var release=AutoUpdater.candidate();var model=kiru.swing.web.WebUi.page("settings","Mise à jour",caption);model.addProperty("section","Minerite Companion");var rows=new com.google.gson.JsonArray();rows.add(kiru.swing.web.WebUi.object("id","version","type","info","label","Version","help","Votre configuration est conservée.","value",release==null?AutoUpdater.current():release.version()));rows.add(kiru.swing.web.WebUi.object("id","state","type","info","label",caption,"help",state==AutoUpdater.State.READY?"L’installation se fera à la fermeture du jeu.":state==AutoUpdater.State.FAILED?"Réessayez plus tard. Votre installation actuelle reste disponible.":state==AutoUpdater.State.DOWNLOADING?"Vous pouvez continuer à jouer.":"La mise à jour s’installera à la fermeture du jeu.","value",state==AutoUpdater.State.DOWNLOADING?Math.round(AutoUpdater.progress()*100)+" %":""));model.add("rows",rows);var footer=new com.google.gson.JsonArray();if(state==AutoUpdater.State.AVAILABLE)footer.add(kiru.swing.web.WebUi.object("id","accept","label","Mettre à jour","disabled",kiru.swing.addons.NativeAddonManager.busyOrPending()));footer.add(kiru.swing.web.WebUi.object("id","notes","label","Notes de version"));footer.add(kiru.swing.web.WebUi.object("id","back","label",state==AutoUpdater.State.AVAILABLE?"Plus tard":"Retour"));model.add("footer",footer);return model;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var state=AutoUpdater.state();accept.visible=state==AutoUpdater.State.AVAILABLE;accept.active=!kiru.swing.addons.NativeAddonManager.busyOrPending();back.setMessage(Component.literal(state==AutoUpdater.State.AVAILABLE?"Plus tard":"Retour"));
        UiTheme.screen(g,x,y,w,202);UiTheme.label(g,"Minerite Companion",x+16,y+18,w-32,1.25f,UiTheme.TEXT,true);
        var release=AutoUpdater.candidate();String version=release==null?AutoUpdater.current():release.version();
        String title=switch(state){case AVAILABLE->"Une mise à jour est disponible";case DOWNLOADING->"Téléchargement en cours…";case READY->"Prête à être installée";case CURRENT->"Votre version est à jour";case FAILED->"Vérification indisponible";case DEVELOPMENT->"Version de développement";default->"Recherche de mises à jour…";};
        UiTheme.label(g,title,x+16,y+53,w-32,1.05f,UiTheme.TEXT,true);
        UiTheme.label(g,"Version "+version,x+16,y+76,w-154,.9f,UiTheme.MUTED,false);
        String[] lines=switch(state){
            case AVAILABLE->kiru.swing.addons.NativeAddonManager.busyOrPending()?new String[]{"Une installation d’extension est déjà préparée.","Terminez-la ou annulez-la dans Extensions avant","de mettre à jour le Companion."}:new String[]{"Voulez-vous télécharger cette mise à jour ?","Elle sera installée automatiquement à la fermeture","du jeu et utilisée au prochain lancement."};
            case DOWNLOADING->new String[]{"Vous pouvez continuer à jouer.","Le téléchargement se poursuit en arrière-plan.",Math.round(AutoUpdater.progress()*100)+" %"};
            case READY->new String[]{"Continuez à jouer normalement.","La mise à jour s’installera à la fermeture du jeu.","Votre configuration sera conservée."};
            case FAILED->new String[]{"Le service ne répond pas ou le fichier n’est pas valide.","Votre installation actuelle reste disponible."};
            case DEVELOPMENT->new String[]{"Les installations de développement restent inchangées."};
            case CURRENT->new String[]{"Aucune version compatible plus récente n’a été trouvée."};
            default->new String[]{"Cette vérification ne bloque pas le lancement du jeu."};
        };
        for(int i=0;i<lines.length;i++)UiTheme.label(g,lines[i],x+16,y+103+i*16,w-32,.85f,UiTheme.MUTED,false);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void onClose(){AutoUpdater.later();minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
