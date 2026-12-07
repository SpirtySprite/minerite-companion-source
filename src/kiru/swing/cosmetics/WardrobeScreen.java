package kiru.swing.cosmetics;

import kiru.swing.ui.ClientBrand;

import kiru.swing.hud.SettingsScreen;
import kiru.swing.modules.CosmeticsBridge;
import kiru.swing.modules.ModuleSettings;

public final class WardrobeScreen extends SettingsScreen {
    public WardrobeScreen(){super("Parures et compagnons","Composer une tenue et observer ses animations");}
    @Override protected void describe(){
        var s=LocalCosmetics.settings();
        group("Équipement");
        action("Parcourir le catalogue","Essayer les créations sur votre joueur et composer votre tenue",()->"Catalogue",()->minecraft.gui.setScreen(new CosmeticCatalogScreen(this)));
        toggle("Afficher les créations de "+ClientBrand.name(),"Affiche vos cosmétiques locaux sans changer les réglages Cosmetica",LocalCosmetics::enabled,LocalCosmetics::toggle);
        action("Aperçu sur mon joueur","Observer la tenue de face ou de dos",()->"Voir",()->minecraft.gui.setScreen(new WardrobePreviewScreen(this)));
        action("Modèle d’ailes","Parcourir les cinq paires et choisir celle à porter",()->s.currentWing().label,()->initialGroup(1));
        toggle("Afficher les ailes","Porter le modèle sélectionné dans le dos",()->s.nocturne,()->{s.nocturne=!s.nocturne;ModuleSettings.save();});
        action("Compagnon d’épaule","Choisir le dragon, la méduse ou le fennec",()->LocalCosmetics.label(s.companionStyle),()->{s.nextCompanion();ModuleSettings.save();});
        toggle("Afficher le compagnon","Porter le compagnon sélectionné",()->s.braise,()->{s.braise=!s.braise;ModuleSettings.save();});
        slider("Taille","Ajuster l’envergure des ailes et la taille du compagnon",()->s.size,.65,1.25,"×",value->{s.size=value;ModuleSettings.save();});
        group("Ailes");
        action("Comparer sur mon joueur","Voir les modèles de dos, déployés ou repliés",()->"Aperçu",()->{
            s.equipWing(s.currentWing());
            ModuleSettings.save();
            minecraft.gui.setScreen(new WardrobePreviewScreen(this,true));
        });
        for (var wing : CosmeticSettings.WingStyle.values()) {
            action(wing.label, wing.description, () -> s.nocturne && wing.id.equals(s.wingStyle) ? "Équipées" : "Équiper",
                () -> {s.equipWing(wing);ModuleSettings.save();});
        }
        group("Accessoires");
        action("Aperçu de la tenue","Voir les accessoires équipés sur votre joueur",()->"Voir",()->minecraft.gui.setScreen(new WardrobePreviewScreen(this)));
        action("Ceinture","Alterner entre l’astrolabe et l’obi aux lanternes",()->LocalCosmetics.label(s.beltStyle),()->{s.nextBelt();ModuleSettings.save();});
        toggle("Afficher la ceinture","Porter la ceinture sélectionnée à la taille",()->s.orrery,()->{s.orrery=!s.orrery;ModuleSettings.save();});
        for (var slot : CosmeticSettings.Slot.values()) {
            action(slot.label, "Faire défiler les modèles ou retirer cet accessoire",
                () -> LocalCosmetics.label(s.equipped(slot)), () -> {s.nextAccessory(slot);ModuleSettings.save();});
        }
        group("Animations");
        if (LocalCosmetics.hasSignature()) {
            action("Figure signature","Les ailes exécutent cette figure au décollage. Rejouer la séquence de dos",
                () -> "Rejouer", () -> {
                    minecraft.gui.setScreen(new WardrobePreviewScreen(this,true));
                    LocalCosmetics.playSignature();
                });
        }
        action("Position des ailes","Automatique : déployées en vol plané, repliées au sol",()->switch(s.wings){case "open"->"Déployées";case "folded"->"Repliées";default->"Automatique";},()->{s.wings=s.wings.equals("auto")?"open":s.wings.equals("open")?"folded":"auto";ModuleSettings.save();});
        if (s.braise && "braise".equals(s.companionStyle)) {
            toggle("Braise se repose","Le compagnon ferme les yeux et respire doucement",()->s.sleeping,()->{s.sleeping=!s.sleeping;ModuleSettings.save();});
            action("Faire réagir Braise","Il tourne la tête et observe autour de lui",()->"Regarder",()->LocalCosmetics.react(false));
            action("Étirement de Braise","Il ouvre son aile extérieure et s’étire",()->"Étirer",()->LocalCosmetics.react(true));
        }
        group("Cosmetica");
        action("Ouvrir Cosmetica","Le catalogue, les capes et les accessoires Cosmetica restent disponibles",()->"Catalogue",()->CosmeticsBridge.openCatalogue(this));
        info("Visibilité","Ces créations sont visibles sur votre client. Aucun équipement n’est envoyé aux autres joueurs",()->"Locale");
        if(!LocalCosmetics.error().isEmpty())info("Modèles",LocalCosmetics.error(),()->"Indisponibles");
    }
}
