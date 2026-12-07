package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class SmartMiningScreen extends SettingsScreen {
    public SmartMiningScreen(){super("Minage intelligent","Balayage et déplacements coordonnés, sans recherche de minerais");}
    @Override protected void describe(){
        var s=SmartMining.settings();
        group("Exécution");
        action("Démarrer le parcours","Tenez votre pioche et regardez la direction de la première rangée",()->SmartMining.active()?"En cours":"Démarrer",SmartMining::start);
        action("Arrêter immédiatement","Arrêter le déplacement et le minage depuis cette interface",()->SmartMining.active()?"Arrêter":"À l’arrêt",()->SmartMining.stop("Arrêt manuel"));
        toggle("Activer le module","Le raccourci est configurable dans les touches de Minecraft : "+SmartMining.binding(),()->s.enabled,()->SmartMining.enabled(!s.enabled));
        info("État du parcours","Les minerais ne changent jamais la destination du parcours",SmartMining::status);
        info("Obstacles","Change de rangée après 2 secondes de collision sans résultat, ou 5 secondes sans déplacement ; arrêt après quatre tentatives sans issue",()->"Contournement automatique");
        info("Débit observé","Blocs confirmés à proximité des attaques ; une estimation, pas un compteur serveur personnel",SmartMining::rate);
        group("Technique de minage");
        toggle("Balayage dolphin","Balaie la caméra et compense avec les touches gauche et droite ; désactivez pour retrouver le parcours classique",()->s.dolphinSweep,()->{s.dolphinSweep=!s.dolphinSweep;ModuleSettings.save();});
        slider("Amplitude du balayage","Angle de chaque côté de la direction du parcours ; 40° donne un balayage total de 80°",()->s.sweepAngle,5,75," °",v->{s.sweepAngle=v;ModuleSettings.save();});
        preciseSlider("Durée d’un aller-retour","Cadence du balayage ; automatiquement ralentie si la vitesse de rotation ne suffit pas",()->s.sweepSeconds,.5,4," s",v->{s.sweepSeconds=v;ModuleSettings.save();});
        slider("Inclinaison du balayage","0° garde la visée horizontale ; les blocs sous vos pieds restent exclus",()->s.sweepPitch,-15,15," °",v->{s.sweepPitch=v;ModuleSettings.save();});
        info("Portée utilisée","Utilise la portée accordée par le serveur, y compris au-delà de 5 blocs",()->{var p=net.minecraft.client.Minecraft.getInstance().player;return p==null?"En jeu uniquement":String.format(java.util.Locale.ROOT,"%.1f blocs",p.blockInteractionRange());});
        group("Rendement");
        toggle("Optimiser les BPS","Compare la marche et le sprint sur des fenêtres de 4 secondes ; adapte l’allure et remplit la zone de minage",()->s.optimiseBps,()->{s.optimiseBps=!s.optimiseBps;ModuleSettings.save();});
        info("Bordures","Changement de rangée avant les limites X et Z",()->"−10 000 à +10 000");
        slider("Marge de virage","Distance conservée avant la bordure pour tourner",()->s.turnMargin,3,32," blocs",v->{s.turnMargin=v;ModuleSettings.save();});
        slider("Vitesse de rotation","La marche attend que la vue soit alignée sur la prochaine direction",()->s.turnSpeed,5,90," °/tick",v->{s.turnSpeed=v;ModuleSettings.save();});
        group("Zone de la pioche");
        info("Lecture automatique","Minage I : 3 × 1 × 1 ; Minage II : 3 × 3 × 2. Les autres cas utilisent 1 × 1 × 1 sans gabarit manuel",()->"Description de la pioche");
        toggle("Gabarit manuel","Utilisez les dimensions confirmées de votre pioche, notamment pour Minage III",()->s.manualFootprint,()->{s.manualFootprint=!s.manualFootprint;ModuleSettings.save();});
        slider("Largeur","Largeur minée, utilisée aussi pour espacer les rangées",()->s.width,1,9," blocs",v->{s.width=(int)Math.round(v);ModuleSettings.save();});
        slider("Hauteur","Nombre de blocs minés verticalement",()->s.height,1,9," blocs",v->{s.height=(int)Math.round(v);ModuleSettings.save();});
        slider("Profondeur","Nombre de couches minées vers l’avant",()->s.depth,1,5," blocs",v->{s.depth=(int)Math.round(v);ModuleSettings.save();});
    }
    @Override protected String defaultStatus(){return SmartMining.status();}
}
