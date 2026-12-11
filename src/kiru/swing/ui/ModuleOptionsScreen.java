package kiru.swing.ui;

import kiru.swing.hud.HudLayout;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.modules.ModuleCatalog;
import net.minecraft.client.gui.screens.Screen;


public final class ModuleOptionsScreen extends SettingsScreen {
    public enum Page { ALL, TOOL, APPEARANCE, PANELS }
    private final Page page;
    private final String id;
    private final Screen parent;
    public ModuleOptionsScreen(String id,Screen parent){this(id,parent,Page.ALL);}
    public ModuleOptionsScreen(String id,Screen parent,Page page){super(ModuleCatalog.name(id),ModuleCatalog.category(id));this.id=id;this.parent=parent;this.page=page;}
    private UiOptions.ModuleView s(){return UiOptions.current.module(id);}
    @Override protected String customizationModule(){return page==Page.ALL?id:null;}
    @Override protected String backLabel(){
        if(parent instanceof CompanionSettingsScreen)return "Retour aux réglages";
        if(parent instanceof kiru.swing.modules.HubScreen)return "Retour aux modules";
        return "Retour";
    }
    @Override protected void describe(){
        if(page==Page.TOOL){toolRows();return;}
        if(page==Page.PANELS){panelRows();return;}
        if(page==Page.ALL){
        group("Fonctionnement");
        toggle(id.equals("cosmetics")?"Afficher les accessoires 3D":"Activer le module","Utilise le même réglage que l’interrupteur du hub",()->kiru.swing.modules.ModuleControls.enabled(id),()->kiru.swing.modules.ModuleControls.toggle(id));
        if(minecraft.player!=null)action("Options détaillées","Réglages propres à cet outil et aperçu en jeu",()->"Ouvrir",()->kiru.swing.modules.ModuleControls.open(id));
        else info("Options détaillées","Les écrans liés au monde et au serveur sont disponibles en partie",()->"En jeu");
        }
        group("Dans le catalogue");
        choice("Style de cette carte","Choisissez directement le rendu de ce module",java.util.Arrays.stream(SurfaceStyle.values()).map(SurfaceStyle::label).toList(),()->s().style==null?0:s().style.ordinal(),index->{s().style=SurfaceStyle.values()[index];InterfaceTheme.save();});
        toggle("Épingler en favori","Place ce module avant les autres dans sa catégorie",()->s().favourite,()->{s().favourite=!s().favourite;InterfaceTheme.save();});
        field("Nom personnalisé","Laissez vide pour conserver le nom d’origine du module",()->s().alias,text->{s().alias=text;InterfaceTheme.save();});
        toggle("Icône du module","Afficher son icône si les icônes sont activées dans les réglages généraux",()->s().icon,()->{s().icon=!s().icon;InterfaceTheme.save();});
        toggle("Description","Afficher l’aide sous le nom si les descriptions générales sont activées",()->s().description,()->{s().description=!s().description;InterfaceTheme.save();});
        field("Accent de la carte","Trait de sélection dans le hub : vide pour l’accent global, sinon code hexadécimal",()->s().accent,text->{
            if(text.isBlank()){s().accent="";InterfaceTheme.save();return;}
            if(!text.strip().matches("#?[0-9a-fA-F]{6}")){message="Saisissez six caractères hexadécimaux";return;}
            s().accent=UiOptions.hex(text,UiOptions.current.accent);InterfaceTheme.save();message="Couleur du module enregistrée";
        });
        if(page==Page.ALL&&!ModuleCatalog.widgets(id).isEmpty())panelRows();
        group("Raccourcis et options");
        action("Gérer les raccourcis","Modifier les touches du client et vérifier les conflits",()->"Ouvrir",()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this)));
        action("Rétablir cette carte","Réinitialise uniquement son nom, son accent et ses préférences dans le hub",()->"Rétablir",()->{UiOptions.current.modules.remove(id);InterfaceTheme.save();});
    }
    private void panelRows(){
        for(var widget:ModuleCatalog.widgets(id)){
            group(ModuleCatalog.widgetName(widget));
            var panel=HudLayout.panel(widget);
            slider("Taille du panneau","Échelle à l’écran",()->panel.scale*100,40,250," %",v->{panel.scale=v/100;HudLayout.save();});
            slider("Opacité du fond","Conserve la lisibilité des valeurs",()->panel.opacity*100,0,100," %",v->{panel.opacity=v/100;HudLayout.save();});
            action("Réglages du panneau","Fond, bordure, style et position",()->"Ouvrir",()->minecraft.gui.setScreen(new HudPanelSettingsScreen(widget,this)));
            if(minecraft.player!=null)action("Déplacer à la souris","Placer ce panneau en jeu",()->"Déplacer",()->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(widget,this)));
        }
    }

    private void toolRows(){
        switch(id){
            case "session" -> {
                group("Session");
                toggle("Revenu horaire","Afficher le gain estimé par heure",()->HudLayout.settings.showHourlyIncome,()->{HudLayout.settings.showHourlyIncome=!HudLayout.settings.showHourlyIncome;HudLayout.save();});
                slider("Objets affichés","Nombre de lignes du bilan de minage",()->HudLayout.settings.dropRows,3,16,"",v->{HudLayout.settings.dropRows=(int)Math.round(v);HudLayout.save();});
                action("Sessions et historique","Consulter les gains, mettre en pause ou démarrer une session",()->"Consulter",()->kiru.swing.modules.ModuleControls.open(id));
            }
            case "crafting" -> {
                group("Fabrication");
                action("Calculer une recette","Choisir un objet à fabriquer et épingler sa quantité",()->"Recettes",()->kiru.swing.modules.ModuleControls.open(id));
                action("Stockages mémorisés","Inclure ou exclure des coffres dans le total disponible",()->"Stockages",()->minecraft.gui.setScreen(new kiru.swing.craft.StorageScreen(this)));
                var profile=kiru.swing.craft.CraftingTracker.profile();
                if(!profile.pinned.isEmpty())field("Quantité épinglée","De 1 à 1 000 000",()->Long.toString(profile.target),value->{
                    try{long n=Long.parseLong(value);if(n>=1&&n<=1_000_000)kiru.swing.craft.CraftingTracker.pin(profile.pinned,n);}catch(NumberFormatException ignored){}
                });
            }
            case "alerts" -> {
                group("Minerais");
                if(minecraft.level!=null){
                    action("Choisir les minerais","Tous les minerais du pack, les filtres et la sélection multiple",()->"Parcourir",()->kiru.swing.modules.ModuleControls.open(id));
                    for(var ore:kiru.swing.alerts.BlockCatalog.entries.stream().limit(5).toList()){
                        toggle(ore.name(),"Annoncer ce minerai lorsqu’il apparaît",()->kiru.swing.alerts.OreAlerts.selected(ore),()->kiru.swing.alerts.OreAlerts.toggle(ore));
                    }
                }else info("Minerais du serveur","Rejoignez une partie pour charger le catalogue du pack.",()->"En jeu");
            }
            case "textures" -> {
                group("Textures");
                if(minecraft.level!=null){
                    action("Atelier des minerais","Tous les blocs et icônes du pack",()->"Parcourir",()->kiru.swing.modules.ModuleControls.open(id));
                    for(String block:java.util.List.of("stone","deepslate")){
                        String name=block.equals("stone")?"Pierre":"Ardoise des abîmes";
                        action(name,"Modifier la texture du bloc et son icône d’inventaire",()->"Modifier",()->{
                            var library=new kiru.swing.appearance.OreAppearanceScreen(this);
                            minecraft.gui.setScreen(library);
                            library.editBlock("block:minecraft:"+block);
                        });
                    }
                }else info("Textures du serveur","Rejoignez une partie pour charger les blocs et les icônes du pack.",()->"En jeu");
            }
            case "clicker" -> {
                group("Mine de poche");
                action("Ouvrir la mine","Reprendre la partie, changer de zone ou gérer la production",()->"Jouer",()->kiru.swing.modules.ModuleControls.open(id));
                for(String[] target:new String[][]{{"crew","Équipe"},{"expeditions","Expéditions"},{"collection","Collection"}}){
                    action(target[1],"Ouvrir cet espace de la mine de poche",()->"Ouvrir",()->{
                        var game=new kiru.swing.clicker.ClickerScreen(this);minecraft.gui.setScreen(game);game.action("clicker:tab",target[0]);
                    });
                }
            }
        }
        if(!ModuleCatalog.widgets(id).isEmpty()){
            var widget=ModuleCatalog.widgets(id).getFirst();
            slider("Taille du panneau","Échelle du panneau en jeu",()->HudLayout.panel(widget).scale*100,40,250," %",v->{HudLayout.panel(widget).scale=v/100;HudLayout.save();});
            slider("Opacité du fond","Appliquée au panneau de ce module",()->HudLayout.panel(widget).opacity*100,0,100," %",v->{HudLayout.panel(widget).opacity=v/100;HudLayout.save();});
        }
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
