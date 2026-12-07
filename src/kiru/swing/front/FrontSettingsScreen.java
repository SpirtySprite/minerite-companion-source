package kiru.swing.front;

import kiru.swing.ui.ClientBrand;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.modules.ModuleSettings;
public final class FrontSettingsScreen extends SettingsScreen {
    public FrontSettingsScreen(){super("Accueil et serveurs","Les menus de "+ClientBrand.name());}
    @Override protected void describe(){
        group("Interface");var settings=FrontSettings.get();
        toggle("Menus de "+ClientBrand.name(),"Accueil, pause et navigateur de serveurs",()->settings.enabled,()->{settings.enabled=!settings.enabled;ModuleSettings.save();});
        info("Favoris","Cliquez sur l’étoile d’un serveur dans le navigateur pour gérer vos favoris",()->Integer.toString(settings.favourites.size()));
    }
}
