package kiru.swing.hud;

public final class PlayUiScreen extends SettingsScreen {
    private final boolean tab;
    public PlayUiScreen(boolean tab){super(tab?"Liste des joueurs":"Barre d’accès rapide",tab?"Maintenez Tab pour afficher les joueurs du serveur":"Cases anthracite, sélection animée et objets du serveur");this.tab=tab;}
    private PlayUiSettings s(){return PlayUiSettings.get();}
    @Override protected void describe(){
        group("Affichage");
        if(tab){
            toggle("Liste personnalisée","Désactivez pour retrouver le Tab de Minecraft",()->s().tab,()->{s().tab=!s().tab;PlayUiSettings.save();});
            sliderDefault("Opacité",94);slider("Opacité","Fond du panneau et des lignes",()->s().tabOpacity*100,20,100,"%",v->{s().tabOpacity=v/100;PlayUiSettings.save();});
            toggle("Latence","Afficher le ping envoyé par le serveur",()->s().tabPing,()->{s().tabPing=!s().tabPing;PlayUiSettings.save();});
            group("Informations du serveur");
            toggle("En-tête du serveur","Conserver les textes, grades et glyphes de l’en-tête",()->s().tabHeader,()->{s().tabHeader=!s().tabHeader;PlayUiSettings.save();});
            toggle("Pied de liste du serveur","Afficher les informations sous la liste",()->s().tabFooter,()->{s().tabFooter=!s().tabFooter;PlayUiSettings.save();});
        }else{
            toggle("Barre personnalisée","Désactivez pour retrouver la barre de Minecraft",()->s().hotbar,()->{s().hotbar=!s().hotbar;PlayUiSettings.save();});
            toggle("Coins arrondis","Désactivez pour des cases carrées",()->s().hotbarRounded,()->{s().hotbarRounded=!s().hotbarRounded;PlayUiSettings.save();});
            sliderDefault("Opacité du fond",85);slider("Opacité du fond","La bordure de sélection reste visible",()->s().hotbarOpacity*100,0,100,"%",v->{s().hotbarOpacity=v/100;PlayUiSettings.save();});
            sliderDefault("Espacement",3);slider("Espacement","Distance entre les neuf cases",()->s().hotbarGap,0,8," px",v->{s().hotbarGap=(int)Math.round(v);PlayUiSettings.save();});
            sliderDefault("Taille des cases",22);slider("Taille des cases","La taille des objets reste celle de Minecraft",()->s().hotbarSize,20,26," px",v->{s().hotbarSize=(int)Math.round(v);PlayUiSettings.save();});
            group("Objets et sélection");
            toggle("Sélection animée","Faire glisser la sélection entre les cases",()->s().hotbarAnimate,()->{s().hotbarAnimate=!s().hotbarAnimate;PlayUiSettings.save();});
            toggle("Quantités","Masquer les nombres conserve l’usure et les délais de réutilisation",()->s().hotbarCounts,()->{s().hotbarCounts=!s().hotbarCounts;PlayUiSettings.save();});
            toggle("Seconde main","Afficher la case si vous tenez un objet dans cette main",()->s().hotbarOffhand,()->{s().hotbarOffhand=!s().hotbarOffhand;PlayUiSettings.save();});
            action("Tester en jeu","Fermer les réglages pour voir le résultat",()->"Voir",()->minecraft.gui.setScreen(null));
        }
    }
}
