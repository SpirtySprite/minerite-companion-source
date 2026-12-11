package kiru.swing.menus;

import kiru.swing.hud.SettingsScreen;
import kiru.swing.ui.SurfaceStyle;
import net.minecraft.client.gui.screens.Screen;

public final class InventoryButtonOptionsScreen extends SettingsScreen {
    private final Screen parent;private final InventoryButtonSettings.Shortcut button;
    public InventoryButtonOptionsScreen(Screen parent,InventoryButtonSettings.Shortcut button){super("Personnaliser le bouton","La commande s’exécute uniquement lorsque vous cliquez dans l’inventaire");this.parent=parent;this.button=button;}
    @Override protected void describe(){
        group("Action");
        field("Nom","Affiché au survol du bouton",()->button.label,value->{button.label=value;InventoryButtons.save();});
        field("Commande","Avec ou sans / ; arguments acceptés",()->button.command,value->{var cleaned=InventoryButtonSettings.cleanCommand(value);if(cleaned.isEmpty()&&!value.isBlank()){message="Commande invalide";return;}button.command=cleaned;InventoryButtons.save();});
        toggle("Afficher ce bouton","Conserve ses réglages lorsqu’il est masqué",()->button.enabled,()->{button.enabled=!button.enabled;InventoryButtons.save();});
        group("Apparence");
        var themes=kiru.swing.ui.UiOptions.Theme.values();
        var themeNames=new java.util.ArrayList<String>();
        themeNames.add("Thème global");
        var palette=new kiru.swing.ui.UiOptions();
        for(var theme:themes){palette.theme=theme;themeNames.add(palette.themeName());}
        choice("Thème du bouton","Choisir une palette",themeNames,()->button.theme==null?0:button.theme.ordinal()+1,
            index->{button.theme=index==0?null:themes[index-1];InventoryButtons.save();});
        action("Icône","Objets, blocs, pictogrammes ou objets de votre inventaire",()->"Choisir",()->minecraft.gui.setScreen(new InventoryIconPickerScreen(this,button)));

        if(minecraft.player!=null)action("Utiliser l’objet tenu","Conserve son modèle et ses données visuelles du pack serveur",()->"Utiliser",()->{var stack=minecraft.player.getMainHandItem();if(!stack.isEmpty()){InventoryButtons.capture(button,stack);InventoryButtons.save();message="Icône enregistrée";}else message="Prenez un objet en main";});
        var styles=SurfaceStyle.choices();
        choice("Style du bouton","Choisir une surface",styles.stream().map(SurfaceStyle::label).toList(),
            ()->Math.max(0,styles.indexOf(button.style)),index->{button.style=styles.get(index);InventoryButtons.save();});
        action("Couleur du bouton","Accent propre au bouton, indépendant du thème global",()->button.accent.isBlank()?"Accent global":"#"+button.accent,()->minecraft.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(this,button.accent.isBlank()?kiru.swing.ui.UiOptions.current.accent:button.accent,hex->{button.accent=hex;InventoryButtons.save();})));
        action("Suivre la couleur globale","Efface uniquement la couleur propre à ce bouton",()->"Rétablir",()->{button.accent="";InventoryButtons.save();});
        sliderDefault("Taille",24);slider("Taille","Dimensions du bouton et de son icône",()->button.size,20,40," px",v->{button.size=(int)Math.round(v);InventoryButtons.save();});
        advancedGroup("Saisie avancée","Identifiant technique de l’icône");
        field("Identifiant de l’icône","Exemple : minecraft:diamond ; vide pour une feuille de papier",()->button.icon,value->{var id=InventoryButtonSettings.identifier(value,"");if(id.isEmpty()){message="Format attendu : minecraft:diamond";return;}button.icon=id;button.model="";button.modelData="";InventoryButtons.save();});
        group("Gestion");
        action("Supprimer le bouton","Retire uniquement ce bouton du profil actif",()->"Supprimer",()->{InventoryButtons.settings().profile().buttons.remove(button);InventoryButtons.save();onClose();});
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
