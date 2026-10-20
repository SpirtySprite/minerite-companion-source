package kiru.swing.menus;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class InventoryButtonsSettingsScreen extends SettingsScreen {
    private final Screen parent;
    public InventoryButtonsSettingsScreen(Screen parent){super("Boutons d’inventaire","Placez vos raccourcis, choisissez leurs icônes et leurs commandes");this.parent=parent;}
    private InventoryButtonSettings s(){return InventoryButtons.settings();}
    @Override protected void describe(){
        group("Boutons");
        toggle("Activer les boutons","Dans l’inventaire de survie et l’inventaire créatif",()->s().enabled,()->{s().enabled=!s().enabled;InventoryButtons.save();});
        action("Placer les boutons","Glisser pour déplacer ; clic droit pour personnaliser",()->"Éditeur",()->minecraft.gui.setScreen(new InventoryButtonEditorScreen(this)));
        toggle("Aligner sur la grille","Aide au placement ; les positions restent liées à l’inventaire",()->s().snap,()->{s().snap=!s().snap;InventoryButtons.save();});
        sliderDefault("Pas de la grille",4);slider("Pas de la grille","Espacement des repères dans l’éditeur",()->s().grid,1,16," px",v->{s().grid=(int)Math.round(v);InventoryButtons.save();});
        group("Profils");
        action("Profil actif","Chaque profil conserve ses propres boutons",()->s().profile().name,()->{s().active=(s().active+1)%s().profiles.size();InventoryButtons.save();});
        field("Dupliquer le profil","Nom du nouveau profil ; copie les boutons actuels",()->"",value->{if(s().profiles.size()>=12){message="Limite de 12 profils atteinte";return;}if(value.isBlank())return;s().profiles.add(s().profile().copy(value));s().active=s().profiles.size()-1;InventoryButtons.save();message="Profil créé";});
        field("Nom du profil","Renommer le profil actif",()->s().profile().name,value->{if(!value.isBlank()){s().profile().name=value;InventoryButtons.save();}});
        action("Supprimer ce profil","Les autres profils sont conservés ; le dernier ne peut pas être supprimé",()->s().profiles.size()>1?"Supprimer":"Dernier profil",()->{if(s().profiles.size()>1){s().profiles.remove(s().active);s().active=0;InventoryButtons.save();}});
        group("Personnaliser un bouton");
        for(var button:s().profile().buttons)action(button.label,"Commande, icône, couleur, style, taille et visibilité",()->button.command.isEmpty()?"À configurer":"/"+button.command,()->minecraft.gui.setScreen(new InventoryButtonOptionsScreen(this,button)));
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
