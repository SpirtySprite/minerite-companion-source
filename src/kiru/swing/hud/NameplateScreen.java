package kiru.swing.hud;
public final class NameplateScreen extends SettingsScreen {
    public NameplateScreen(){super("Noms des joueurs","Les noms, couleurs et ic\u00f4nes de grade envoy\u00e9s par Minerite sont conserv\u00e9s");}
    private NameplateSettings s(){return Nameplates.settings();}
    @Override protected void describe(){
        group("Affichage");toggle("Noms personnalis\u00e9s","Ajuster la pr\u00e9sentation des noms des joueurs",()->s().enabled,()->{s().enabled=!s().enabled;PlayUiSettings.save();});
        sliderDefault("Taille",100);slider("Taille","Les ic\u00f4nes de grade suivent la taille du nom",()->s().scale*100,60,180,"%",v->{s().scale=v/100;PlayUiSettings.save();});
        sliderDefault("Distance",48);slider("Distance","Limiter la distance d'affichage des noms d\u00e9j\u00e0 visibles",()->s().distance,8,64," blocs",v->{s().distance=v;PlayUiSettings.save();});
        preciseSlider("Hauteur","D\u00e9caler le nom au-dessus du joueur",()->s().offset,-.2,.6," bloc",v->{s().offset=v;PlayUiSettings.save();});
        group("Fond");toggle("Fond du nom","Afficher un fond derri\u00e8re le texte",()->s().background,()->{s().background=!s().background;PlayUiSettings.save();});
        sliderDefault("Opacit\u00e9",32);slider("Opacit\u00e9","Z\u00e9ro pour un nom sans fond",()->s().opacity*100,0,100,"%",v->{s().opacity=v/100;PlayUiSettings.save();});
        action("Couleur","Choisir la couleur du fond",()->"#"+s().backgroundHex,()->minecraft.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(this,s().backgroundHex,v->{s().backgroundHex=v;PlayUiSettings.save();})));
    }
}
