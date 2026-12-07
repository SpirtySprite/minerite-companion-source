package kiru.swing.addons;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class JavaAddonScreen extends kiru.swing.hud.SettingsScreen {
    private final Screen parent;
    private final JavaAddons.Context addon;
    private JavaAddonScreen(Screen parent, JavaAddons.Context addon) { super(addon.name, "Extension Java · " + addon.version + " · API v1"); this.parent=parent; this.addon=addon; }
    public static SettingsScreen forAddon(Screen parent,String id){return JavaAddons.installed().stream().filter(item->item.id.equals(id)).findFirst().map(item->new JavaAddonScreen(parent,item)).orElse(null);}
    public static void open(Screen parent,String id){var screen=forAddon(parent,id);if(screen!=null)Minecraft.getInstance().gui.setScreen(screen);}
    @Override protected String backLabel(){return "Retour";}
    @Override protected String defaultStatus(){return "Installation, mise à jour et suppression : redémarrage requis";}
    @Override protected void describe(){
        if(!inWorkbench()){
        group("Extension");
        info(addon.name,"Code Java natif · accès complet au client",()->addon.version);
        info("Cycle de vie","Les rappels du client s’arrêtent lors de la désactivation. Les mixins et événements Fabric restent chargés.",()->"Java / Fabric");
        if(!addon.error.isEmpty())info("Diagnostic",addon.error,()->"Erreur");
        }
        for(var module:JavaAddons.modules())if(module.owner==addon&&(!inWorkbench()||scopedModule().equals(module.id()))){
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
        if(inWorkbench()){
            group("Extension");
            action("Gérer l’extension",addon.name,()->"Ouvrir",()->open(this,addon.id));
        }
    }
    @SuppressWarnings("unchecked") private void booleanRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<Boolean>)setting;toggle(value.name(),value.description(),value::get,()->value.set(!value.get()));}
    @SuppressWarnings("unchecked") private void numberRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<Double>)setting;sliderDefault(value.name(),value.defaultValue());slider(value.name(),value.description(),value::get,value.minimum(),value.maximum(),"",value::set);}
    @SuppressWarnings("unchecked") private void textRow(JavaAddons.Value<?> setting){var value=(fr.minerite.companion.api.CompanionApi.Setting<String>)setting;field(value.name(),value.description(),value::get,value::set);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
