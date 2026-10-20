package kiru.swing.ui;

import kiru.swing.hud.HudLayout;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.modules.ModuleCatalog;
import net.minecraft.client.gui.screens.Screen;

 
public final class ModuleOptionsScreen extends SettingsScreen {
    private final String id;
    private final Screen parent;
    public ModuleOptionsScreen(String id,Screen parent){super(ModuleCatalog.name(id),"Personnalisation du module · réglages enregistrés séparément");this.id=id;this.parent=parent;}
    private UiOptions.ModuleView s(){return UiOptions.current.module(id);}
    @Override protected String backLabel(){return "Retour";}
    @Override protected void describe(){
        group("Fonctionnement");
        toggle(id.equals("cosmetics")?"Afficher les accessoires 3D":"Activer le module","Utilise le même réglage que l’interrupteur du hub",()->kiru.swing.modules.ModuleControls.enabled(id),()->kiru.swing.modules.ModuleControls.toggle(id));
        if(minecraft.player!=null)action("Options détaillées","Réglages propres à cet outil et aperçu en jeu",()->"Ouvrir",()->kiru.swing.modules.ModuleControls.open(id));
        else info("Options détaillées","Les écrans liés au monde et au serveur sont disponibles en partie",()->"En jeu");
        group("Dans le hub");
        action("Style de cette carte","Hériter du style global ou choisir une surface différente",()->s().style==null?"Style global":s().style.label(),()->{var styles=SurfaceStyle.values();s().style=styles[((s().style==null?0:s().style.ordinal())+1)%styles.length];InterfaceTheme.save();});
        toggle("Épingler en favori","Place ce module avant les autres dans sa catégorie",()->s().favourite,()->{s().favourite=!s().favourite;InterfaceTheme.save();});
        field("Nom personnalisé","Laissez vide pour conserver le nom d’origine du module",()->s().alias,text->{s().alias=text;InterfaceTheme.save();});
        toggle("Icône du module","Afficher son icône si les icônes sont activées dans les réglages généraux",()->s().icon,()->{s().icon=!s().icon;InterfaceTheme.save();});
        toggle("Description","Afficher l’aide sous le nom si les descriptions générales sont activées",()->s().description,()->{s().description=!s().description;InterfaceTheme.save();});
        field("Accent de la carte","Trait de sélection dans le hub : vide pour l’accent global, sinon code hexadécimal",()->s().accent,text->{
            if(text.isBlank()){s().accent="";InterfaceTheme.save();return;}
            if(!text.strip().matches("#?[0-9a-fA-F]{6}")){message="Saisissez six caractères hexadécimaux";return;}
            s().accent=UiOptions.hex(text,UiOptions.current.accent);InterfaceTheme.save();message="Couleur du module enregistrée";
        });
        var widgets=ModuleCatalog.widgets(id);
        if(!widgets.isEmpty()){
            group("Panneaux en jeu");
            for(var widget:widgets)action(ModuleCatalog.widgetName(widget),"Visibilité, opacité, fond, bordure, taille et position",()->"Régler",()->minecraft.gui.setScreen(new HudPanelSettingsScreen(widget,this)));
        }
        group("Raccourcis et options");
        action("Gérer les raccourcis","Modifier les touches du Companion et vérifier les conflits",()->"Ouvrir",()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this)));
        action("Rétablir cette carte","Réinitialise uniquement son nom, son accent et ses préférences dans le hub",()->"Rétablir",()->{UiOptions.current.modules.remove(id);InterfaceTheme.save();});
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
