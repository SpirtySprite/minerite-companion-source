package kiru.swing.modules;

import kiru.swing.ui.ClientBrand;
import kiru.swing.hud.SettingsScreen;
public final class CosmeticsScreen extends SettingsScreen {
    public CosmeticsScreen(){super("Wardrobe","Capes, accessories and saved outfits");}
    @Override protected void describe(){
        group("Créations de "+ClientBrand.name());
        action("Catalogue de "+ClientBrand.name(),"Parcourir les pièces et les essayer sur votre joueur",()->"Parcourir",()->minecraft.gui.setScreen(new kiru.swing.cosmetics.CosmeticCatalogScreen(this)));
        action("Parures et compagnons","Régler la taille, les animations et la visibilité de votre tenue",()->"Réglages",()->minecraft.gui.setScreen(new kiru.swing.cosmetics.WardrobeScreen()));
        group("Wardrobe");
        action("Browse cosmetics","Preview and equip cosmetics from the online catalogue",()->"Browse",()->{CosmeticsBridge.openCatalogue(this);if(!CosmeticsBridge.error.isEmpty())message=CosmeticsBridge.error;});
        toggle("Show 3D accessories","Display equipped hats, back items and other accessories",CosmeticsBridge::accessories,CosmeticsBridge::toggleAccessories);
        action("Capes and outfits","Manage your cape and save complete outfits",()->"Open",()->CosmeticsBridge.openCatalogue(this));
        group("About");
        info("Catalogue inclus","Cosmetica fournit le catalogue et le rendu des cosmétiques",()->"Cosmetica");
        info("Service en ligne","Si le catalogue ou la connexion expire, réessayez plus tard : les services Cosmetica doivent être disponibles",()->"Connexion requise");
        action("Account","Equipping online cosmetics may require signing in",()->"Open",()->CosmeticsBridge.openCatalogue(this));
    }
}
