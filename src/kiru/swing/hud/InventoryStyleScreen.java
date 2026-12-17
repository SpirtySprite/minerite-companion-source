package kiru.swing.hud;

public final class InventoryStyleScreen extends SettingsScreen {
    public InventoryStyleScreen(){super("Inventaire","Votre équipement, la fabrication et vos objets avec le thème de l’interface");}
    private PlayUiSettings s(){return PlayUiSettings.get();}
    @Override protected void describe(){
        group("Apparence");
        toggle("Aperçu interactif des shulkers","Survolez une shulker et maintenez le raccourci pour examiner son contenu.",()->s().shulkerPreview,()->{s().shulkerPreview=!s().shulkerPreview;PlayUiSettings.save();});
        action("Raccourci des shulkers","Par défaut, Ctrl gauche et Ctrl droit ouvrent l’aperçu.",kiru.swing.ui.ShulkerBinding::label,
            ()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this,kiru.swing.ui.ShulkerBinding.NAME)));
        action("Boutons d’inventaire","Placez des raccourcis avec vos icônes, styles et commandes",()->"Personnaliser",()->minecraft.gui.setScreen(new kiru.swing.menus.InventoryButtonsSettingsScreen(this)));
        toggle("Catalogue de recettes","Recettes connues du client et de Minerite, avec recherche par nom ou raret\u00e9",()->s().recipeSidebar,()->{s().recipeSidebar=!s().recipeSidebar;PlayUiSettings.save();});
        toggle("Inventaire personnalisé","Désactivez pour retrouver l’inventaire de Minecraft",()->s().inventory,()->{s().inventory=!s().inventory;PlayUiSettings.save();});
        sliderDefault("Opacité du panneau",94);slider("Opacité du panneau","Les cases et les objets restent lisibles",()->s().inventoryOpacity*100,30,100,"%",v->{s().inventoryOpacity=v/100;PlayUiSettings.save();});
        toggle("Aperçu du personnage","Afficher votre skin, votre armure et vos cosmétiques",()->s().inventoryPlayer,()->{s().inventoryPlayer=!s().inventoryPlayer;PlayUiSettings.save();});
        action("Ouvrir l’inventaire","Tester le résultat avec votre équipement",()->"Ouvrir",()->{if(minecraft.player!=null)minecraft.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player));});
    }
}
