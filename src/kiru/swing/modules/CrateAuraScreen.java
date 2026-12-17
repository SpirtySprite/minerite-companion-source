package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;
import kiru.swing.hud.HudLayout;

public final class CrateAuraScreen extends SettingsScreen {
    private boolean confirmClear;
    public CrateAuraScreen(){
        super("Aura de coffres","Gardez les clés dans votre inventaire et restez immobile près des coffres.");
    }
    @Override protected void describe(){
        group("Ouverture");
        action("Ouvrir les coffres","Utilise toutes les clés reconnues à portée. Déplacez-vous pour arrêter.",
                ()->CrateAura.active()?"Arrêter":"Démarrer",CrateAura::toggle);
        action("Raccourci","Pour associer un coffre, visez-le avec sa clé en main, puis utilisez Accroupi + raccourci.",
                CrateAura::binding,()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.crates")));
        info("État","Seules les clés consommées sont comptabilisées.",CrateAura::status);
        slider("Animation","Délai avant de réutiliser le même type de coffre",()->ModuleSettings.data.crateSeconds,
                5,20," s",n->{ModuleSettings.data.crateSeconds=(int)Math.round(n);ModuleSettings.save();});
        sliderDefault("Animation",5);
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.player!=null && mc.level!=null){
            var snapshot=new CrateAura(mc.player);
            var targets=CrateTargets.scan(mc);
            info("Clés en inventaire","Hors shulkers et coffre de l’Ender",()->Integer.toString(snapshot.batch.left()));
            for(var k:CrateAura.TYPES){
                int n=snapshot.counts[k.ordinal()];
                if(n==0)continue;
                var hits=targets.get(k);
                String state=hits==null?"À associer":hits.stream().anyMatch(t->t.hit(mc)!=null)?"À portée":"Hors portée";
                info(k.label,state,()->n+" · "+state);
            }
        }
        action("Effacer les associations","Les associations manuelles sont aussi effacées au changement de monde.",
                ()->"Effacer",CrateAura::clearBindings);
        group("Butin des coffres");
        toggle("Afficher le butin","Affiche sept lignes par page. Les pages défilent toutes les cinq secondes.",
                ()->HudLayout.settings.crateLoot.visible,()->{
                    HudLayout.settings.crateLoot.visible=!HudLayout.settings.crateLoot.visible;
                    HudLayout.save();
                });
        action("Position et taille","Déplacer le panneau et régler son échelle",()->"Éditer le HUD",
                ()->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(HudLayout.Widget.CRATE_LOOT,this)));
        action("Effacer le butin",confirmClear?"Confirmer la suppression du cumul de ce profil ?":"Les objets de votre inventaire restent en place.",
                ()->confirmClear?"Confirmer":"Effacer",()->{
                    if(confirmClear){CrateLoot.clear();message="Cumul effacé.";}
                    confirmClear=!confirmClear;
                });
        for(var item:CrateLoot.rows())info(item.name(),"Objets reçus pendant les ouvertures",()->"×"+item.count());
    }
}
