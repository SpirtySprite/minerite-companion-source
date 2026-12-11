package kiru.swing.ui;

import kiru.swing.hud.*;
import net.minecraft.client.gui.screens.Screen;

public final class HudPanelSettingsScreen extends SettingsScreen {
    private final HudLayout.Widget widget;
    private final Screen parent;
    public HudPanelSettingsScreen(HudLayout.Widget widget,Screen parent){super(kiru.swing.modules.ModuleCatalog.widgetName(widget),"Apparence et position de ce panneau uniquement");this.widget=widget;this.parent=parent;}
    private PanelLayout s(){return HudLayout.panel(widget);}
    @Override protected String backLabel(){return "Retour";}
    @Override protected void describe(){
        group("Affichage");
        choice("Style de ce panneau","Choisissez un style ; les autres panneaux ne changent pas",java.util.Arrays.stream(SurfaceStyle.values()).map(SurfaceStyle::label).toList(),()->s().style==null?0:s().style.ordinal(),index->{s().style=SurfaceStyle.values()[index];HudLayout.save();});
        action("Styles du HUD","Comparer et appliquer un style global ; conserve les positions",()->"Aperçus",()->minecraft.gui.setScreen(new ThemeGalleryScreen(this,3)));
        toggle("Afficher le panneau","Conserve les données et les réglages lorsque le panneau est masqué",()->s().visible,()->{s().visible=!s().visible;HudLayout.save();});
        toggle("Fond du panneau","Désactivez pour ne garder que son contenu",()->s().background,()->{s().background=!s().background;HudLayout.save();});
        sliderDefault("Opacité du fond",100);slider("Opacité du fond","Les textes et les objets gardent leur lisibilité",()->s().opacity*100,0,100,"%",v->{s().opacity=v/100;HudLayout.save();});
        toggle("Bordure","Contour discret autour du panneau",()->s().border,()->{s().border=!s().border;HudLayout.save();});
        toggle("Coins arrondis","Suivre l’arrondi global ; désactivez pour des coins carrés",()->s().rounded,()->{s().rounded=!s().rounded;HudLayout.save();});
        group("Position et taille");
        sliderDefault("Taille du panneau",widget==HudLayout.Widget.SESSION?85:100);slider("Taille du panneau","La taille effective reste limitée par les dimensions de l’écran",()->s().scale*100,40,250,"%",v->{s().scale=v/100;HudLayout.save();});
        sliderDefault("Position horizontale",0);slider("Position horizontale","Position manuelle : gauche à droite de l’écran",()->s().x*100,0,100,"%",v->{s().x=v/100;s().positioned=true;HudLayout.save();});
        sliderDefault("Position verticale",0);slider("Position verticale","Position manuelle : haut à bas de l’écran",()->s().y*100,0,100,"%",v->{s().y=v/100;s().positioned=true;HudLayout.save();});
        action("Placement automatique","Retrouver le placement prévu ; conserve la taille et le style",()->s().positioned?"Activer":"Actif",()->{s().positioned=false;HudLayout.save();});
        if(minecraft.player!=null)action("Placer à la souris","Ouvrir l’éditeur ; H masque ou réaffiche ses réglages",()->"Éditeur",()->minecraft.gui.setScreen(new HudEditor(widget,this)));
        group("Réinitialiser");
        action("Rétablir ce panneau","Rétablit sa position, sa taille et son style d’origine",()->"Rétablir",()->{HudLayout.reset(widget);HudLayout.save();});
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
