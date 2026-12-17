package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class QuietTnt {
    private QuietTnt(){}
    public static boolean enabled(){return ModuleSettings.data.quietTnt && RemoteModules.allowed("quiettnt");}
    static void toggle(){ModuleSettings.data.quietTnt=!ModuleSettings.data.quietTnt;ModuleSettings.save();}
    public static boolean particles(){return enabled() && ModuleSettings.data.hideBlast;}
    public static boolean debris(){return enabled() && ModuleSettings.data.hideDebris;}
    public static boolean smoke(){return enabled() && ModuleSettings.data.hideFuseSmoke;}
    public static boolean flash(){return enabled() && ModuleSettings.data.hideFuseFlash;}
    static boolean sound(String namespace,String path,boolean blast,boolean fuse){
        return namespace.equals("minecraft") && (blast && path.equals("entity.generic.explode")
                || fuse && path.equals("entity.tnt.primed"));
    }
    public static boolean mute(net.minecraft.resources.Identifier id){
        return enabled() && sound(id.getNamespace(),id.getPath(),ModuleSettings.data.muteBlast,ModuleSettings.data.muteFuse);
    }
    static final class Options extends SettingsScreen {
        Options(){super("TNT discrète","Masquez les effets sans modifier les blocs, les dégâts ou le recul.");}
        @Override protected void describe(){
            var cfg=ModuleSettings.data;
            group("Explosion");
            toggle("Nuage d’explosion","Masquer les particules d’explosion communes à Minecraft",()->cfg.hideBlast,
                ()->{cfg.hideBlast=!cfg.hideBlast;ModuleSettings.save();});
            toggle("Débris","Masquer les projections de blocs des explosions",()->cfg.hideDebris,
                ()->{cfg.hideDebris=!cfg.hideDebris;ModuleSettings.save();});
            toggle("Son d’explosion","Couper le bruit des explosions génériques, y compris les creepers",()->cfg.muteBlast,
                ()->{cfg.muteBlast=!cfg.muteBlast;ModuleSettings.save();});
            group("Amorçage");
            toggle("Fumée de la mèche","Masquer uniquement la fumée de la TNT amorcée",()->cfg.hideFuseSmoke,
                ()->{cfg.hideFuseSmoke=!cfg.hideFuseSmoke;ModuleSettings.save();});
            toggle("Flash blanc","Supprimer le clignotement de la TNT en gardant son modèle visible",()->cfg.hideFuseFlash,
                ()->{cfg.hideFuseFlash=!cfg.hideFuseFlash;ModuleSettings.save();});
            toggle("Son de la mèche","Couper le sifflement de la TNT",()->cfg.muteFuse,
                ()->{cfg.muteFuse=!cfg.muteFuse;ModuleSettings.save();});
        }
    }
}
