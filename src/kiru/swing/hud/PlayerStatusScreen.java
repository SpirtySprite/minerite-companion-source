package kiru.swing.hud;
public final class PlayerStatusScreen extends SettingsScreen {
    public PlayerStatusScreen(){super("\u00c9tat du joueur","Sant\u00e9, faim, armure et exp\u00e9rience assorties \u00e0 la barre d'acc\u00e8s rapide");}
    private PlayerStatusSettings s(){return PlayerStatusHud.settings();}
    @Override protected void describe(){
        group("Pr\u00e9sentation");toggle("HUD personnalis\u00e9","D\u00e9sactivez pour retrouver les indicateurs de Minecraft",()->s().enabled,()->{s().enabled=!s().enabled;PlayUiSettings.save();});
        action("Disposition","Deux pr\u00e9sentations : compacte ou d\u00e9taill\u00e9e",()->s().layout==PlayerStatusSettings.Layout.COMPACT?"Compacte":"D\u00e9taill\u00e9e",()->{s().layout=s().layout==PlayerStatusSettings.Layout.COMPACT?PlayerStatusSettings.Layout.FULL:PlayerStatusSettings.Layout.COMPACT;PlayUiSettings.save();});
        sliderDefault("Opacit\u00e9 du fond",80);slider("Opacit\u00e9 du fond","Les valeurs restent lisibles lorsque le fond est transparent",()->s().opacity*100,0,100,"%",v->{s().opacity=v/100;PlayUiSettings.save();});
        sliderDefault("Distance de la barre",4);slider("Distance de la barre","Espace au-dessus des objets de la barre rapide",()->s().offset,2,60," px",v->{s().offset=(int)v;PlayUiSettings.save();});
        toggle("Valeurs chiffr\u00e9es","Afficher les quantit\u00e9s avec les jauges",()->s().numbers,()->{s().numbers=!s().numbers;PlayUiSettings.save();});
        group("Indicateurs");
        toggle("Masquer tous les indicateurs","Masque ce HUD et les barres de santé, faim, armure et XP de Minecraft. Le module reste activé.",()->s().hideAll,()->{s().hideAll=!s().hideAll;PlayUiSettings.save();});
        toggle("Santé","Afficher les points de vie et les cœurs d’absorption",()->s().healthVisible,()->{s().healthVisible=!s().healthVisible;PlayUiSettings.save();});
        toggle("Faim","Afficher votre niveau de nourriture",()->s().foodVisible,()->{s().foodVisible=!s().foodVisible;PlayUiSettings.save();});
        toggle("Armure","Afficher les points de protection",()->s().armorVisible,()->{s().armorVisible=!s().armorVisible;PlayUiSettings.save();});
        toggle("Expérience","Afficher le niveau et la progression vers le suivant",()->s().xpVisible,()->{s().xpVisible=!s().xpVisible;PlayUiSettings.save();});
        toggle("Air sous l’eau","Afficher l’oxygène uniquement lorsque vous en manquez",()->s().airVisible,()->{s().airVisible=!s().airVisible;PlayUiSettings.save();});
        toggle("Monture","Afficher la santé de la monture et sa barre de saut",()->s().mountVisible,()->{s().mountVisible=!s().mountVisible;PlayUiSettings.save();});
        action("Déplacer et redimensionner","Choisir la position et la taille dans l’éditeur du HUD",()->"Modifier le HUD",()->minecraft.gui.setScreen(new HudEditor(HudLayout.Widget.STATUS,this)));
        group("Couleurs");
        colour("Sant\u00e9",()->s().health,v->s().health=v);colour("Faim",()->s().food,v->s().food=v);colour("Armure",()->s().armor,v->s().armor=v);colour("Exp\u00e9rience",()->s().xp,v->s().xp=v);
        action("Tester en jeu","Fermer les r\u00e9glages pour voir votre HUD",()->"Voir",()->minecraft.gui.setScreen(null));
    }
    private void colour(String name,java.util.function.Supplier<String> value,java.util.function.Consumer<String> change){action(name,"Choisir la couleur de la jauge",()->"#"+value.get(),()->minecraft.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(this,value.get(),v->{change.accept(v);PlayUiSettings.save();})));}
}
