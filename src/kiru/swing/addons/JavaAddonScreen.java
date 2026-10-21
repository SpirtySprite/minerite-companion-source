package kiru.swing.addons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class JavaAddonScreen extends kiru.swing.hud.SettingsScreen {
    private final Screen parent;
    private final JavaAddons.Context addon;
    private JavaAddonScreen(Screen parent, JavaAddons.Context addon) { super(addon.name, "Extension Java · " + addon.version + " · API v1"); this.parent=parent; this.addon=addon; }
    public static void open(Screen parent,String id) { JavaAddons.installed().stream().filter(item->item.id.equals(id)).findFirst().ifPresent(item->Minecraft.getInstance().gui.setScreen(new JavaAddonScreen(parent,item))); }
    @Override protected String backLabel(){return "Retour";}
    @Override protected String defaultStatus(){return "Installation, mise à jour et suppression : redémarrage requis";}
    @Override protected void describe(){
        group("Extension");
        info(addon.name,"Code Java natif · accès complet au client",()->addon.version);
        info("Cycle de vie","La désactivation arrête les callbacks gérés par Companion ; les mixins et événements Fabric restent chargés",()->"Java / Fabric");
        if(!addon.error.isEmpty())info("Diagnostic",addon.error,()->"Erreur");
        for(var module:JavaAddons.modules())if(module.owner==addon){
            group(module.definition.name());
            toggle("Activer ce module",module.definition.description(),module::active,()->module.enabled(!module.enabled()));
            info("État",module.status(),module::status);
            for(var setting:module.settings)switch(setting.type()){
                case BOOLEAN->booleanRow(setting);
                case NUMBER->numberRow(setting);
                case TEXT->textRow(setting);
            }
            for(var action:module.actions)action(action.name(),action.description(),()->module.active()?"Ouvrir":"Désactivé",action.callback());
        }
    }
    @SuppressWarnings("unchecked") private void booleanRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<Boolean>)setting;toggle(value.name(),value.description(),value::get,()->value.set(!value.get()));}
    @SuppressWarnings("unchecked") private void numberRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<Double>)setting;sliderDefault(value.name(),value.defaultValue());slider(value.name(),value.description(),value::get,value.minimum(),value.maximum(),"",value::set);}
    @SuppressWarnings("unchecked") private void textRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<String>)setting;field(value.name(),value.description(),value::get,value::set);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
