package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
public final class ZoomScreen extends SettingsScreen {
    public ZoomScreen(){super("Zoom","Maintenez la touche et utilisez la molette pour ajuster le grossissement");}
    private ZoomSettings s(){return SmoothZoom.settings();}
    private void save(){s().sanitize();ModuleSettings.save();}
    @Override protected void describe(){
        group("Zoom");toggle("Activer le zoom","Le champ de vision revient \u00e0 la normale en rel\u00e2chant la touche",()->s().enabled,()->{s().enabled=!s().enabled;save();});
        action("Raccourci","C par d\u00e9faut ; modifiable dans le gestionnaire de raccourcis",SmoothZoom::binding,()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.zoom")));
        preciseSlider("Grossissement initial","Zoom appliqu\u00e9 en maintenant la touche",()->s().factor,1.25,16," \u00d7",v->{s().factor=v;save();});
        sliderDefault("Transition",180);slider("Transition","Dur\u00e9e des mouvements d'entr\u00e9e, de sortie et d'ajustement",()->s().transitionMillis,0,500," ms",v->{s().transitionMillis=(int)v;save();});
        group("Molette et vis\u00e9e");toggle("Ajuster avec la molette","Pendant le zoom, la molette ne change pas l'objet en main",()->s().scroll,()->{s().scroll=!s().scroll;save();});
        sliderDefault("Pas de la molette",20);slider("Pas de la molette","Variation de grossissement par cran",()->s().wheelStep*100,5,50,"%",v->{s().wheelStep=v/100;save();});
        toggle("Adapter la sensibilit\u00e9","Ralentir la vis\u00e9e selon le grossissement, sans modifier vos options Minecraft",()->s().scaleSensitivity,()->{s().scaleSensitivity=!s().scaleSensitivity;save();});
        toggle("M\u00e9moriser le grossissement","Retrouver le dernier r\u00e9glage de molette au prochain maintien",()->s().remember,()->{s().remember=!s().remember;save();});
    }
}
