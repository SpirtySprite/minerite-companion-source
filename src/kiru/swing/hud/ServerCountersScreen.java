package kiru.swing.hud;

public final class ServerCountersScreen extends SettingsScreen {
    public ServerCountersScreen(){super("Compteurs du serveur","Solde, gemmes et prestige · valeurs envoyées par Minerite");}
    @Override protected void describe(){
        group("Affichage");
        toggle("Remplacer les compteurs du serveur","Désactivez pour retrouver l’affichage d’origine",()->HudLayout.settings.serverCounters,()->{HudLayout.settings.serverCounters=!HudLayout.settings.serverCounters;HudLayout.save();});
        for(var widget:new HudLayout.Widget[]{HudLayout.Widget.BALANCE,HudLayout.Widget.GEMS,HudLayout.Widget.PRESTIGE}){
            String label=switch(widget){case BALANCE->"Solde";case GEMS->"Gemmes";default->"Prestige";};
            toggle(label,"Afficher ce compteur en jeu",()->HudLayout.panel(widget).visible,()->{HudLayout.panel(widget).visible=!HudLayout.panel(widget).visible;HudLayout.save();});
            action("Déplacer : "+label,"Position et taille indépendantes dans l’éditeur",()->"Modifier",()->minecraft.gui.setScreen(new HudEditor(widget,this)));
        }
    }
}
