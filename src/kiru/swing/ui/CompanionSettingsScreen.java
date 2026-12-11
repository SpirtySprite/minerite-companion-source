package kiru.swing.ui;

import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;


public final class CompanionSettingsScreen extends SettingsScreen {
    private final Screen parent;
    public CompanionSettingsScreen(Screen parent){super("Réglages","Commencez par l’essentiel. Chaque rubrique explique ce qu’elle change.");this.parent=parent;}
    @Override protected String backLabel(){return "Retour";}
    private UiOptions s(){return UiOptions.current;}
    @Override protected void describe(){
        group("Pour commencer","Les réglages courants, sans parcourir toutes les options. Les réglages avancés restent dans leurs rubriques et dans la recherche.");
        action("Couleurs et thème","Donner votre style à l’interface",()->"Apparence",()->showGroup("Apparence"));
        action("Menus trop petits ou trop grands ?","Ajuster leur taille sans modifier celle de Minecraft",()->"Lisibilité",()->showGroup("Lisibilité"));
        action("Organiser les informations en jeu","Déplacer les panneaux, les masquer ou ajuster leur taille",()->"Éditeur HUD",()->minecraft.gui.setScreen(new kiru.swing.hud.HudEditor(null,this)));
        action("Configurer une touche","Voir les raccourcis et résoudre les conflits",()->"Raccourcis",()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this)));
        action("Minage sans réglages compliqués","Détection de la pioche, visée et allure automatiques ; les contrôles manuels restent disponibles",()->"Minage automatique",()->kiru.swing.modules.ModuleWorkbench.open("auto",this));
        action("Chercher une mise à jour","Versions compatibles, téléchargement avec votre accord",()->"Mises à jour",()->showGroup("Mises à jour"));
        group("Apparence","Choisissez un thème et un accent. Les modules et leur configuration ne changent pas.");
        if(s().previousTheme!=null)action("Retrouver mon ancien style","Rétablir la palette et l’accent conservés avant la refonte",()->"Rétablir",()->{s().theme=s().previousTheme;s().accent=UiOptions.hex(s().previousAccent,ClientSkin.hex(ClientSkin.ACCENT));InterfaceTheme.save();});
        action("Thème de l’interface","Comparer dix palettes et les appliquer immédiatement",()->s().themeName(),()->minecraft.gui.setScreen(new ThemeGalleryScreen(this)));
        action("Couleur d’accent","Parcourir les accents prédéfinis",()->"#"+s().accent,()->{
            var colors=java.util.List.of(ClientSkin.hex(ClientSkin.ACCENT),"D4D4D4","E7B35A","72A7F7","74C7A5","E99AB8","B09BEF");
            s().accent=colors.get((colors.indexOf(s().accent)+1)%colors.size());InterfaceTheme.save();
        });
        action("Choisir une couleur","Nuancier avec teinte, saturation et luminosité",()->"Nuancier",()->minecraft.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(this,s().accent,hex->{s().accent=hex;InterfaceTheme.save();})));
        advancedGroup("Couleurs avancées","Pour saisir un accent exact ou rétablir les préférences visuelles. Les thèmes restent disponibles dans Apparence.");
        field("Code couleur","Code hexadécimal de six caractères, avec ou sans #",()->s().accent,text->{
            if(!text.strip().matches("#?[0-9a-fA-F]{6}")){message="Saisissez un code couleur complet, par exemple #" + ClientSkin.hex(ClientSkin.ACCENT);return;}
            s().accent=UiOptions.hex(text,s().accent);InterfaceTheme.save();message="Couleur enregistrée";
        });
        toggle("Contraste renforcé","Rendre les textes secondaires et séparateurs plus visibles",()->s().highContrast,()->{s().highContrast=!s().highContrast;InterfaceTheme.save();});
        action("Rétablir l’apparence","Rétablit les couleurs, la disposition et les animations du client",()->"Rétablir",this::confirmReset);
        group("Catalogue","Disposition des modules, cartes et informations visibles. Toutes les dispositions existantes sont conservées.");
        action("Disposition des modules","Huit dispositions avec aperçu : grille, liste, galerie, inspecteur et rail",()->s().layoutName(),()->minecraft.gui.setScreen(new ThemeGalleryScreen(this,1)));
        action("Style des cartes","Plein, verre fumé, contour, texte seul, ligne, accent ou dégradé",()->s().cardStyle.label(),()->minecraft.gui.setScreen(new ThemeGalleryScreen(this,2)));
        action("Style global du HUD","Dont un affichage transparent sans cartes ni barres décoratives",()->kiru.swing.hud.HudLayout.settings.style.label(),()->minecraft.gui.setScreen(new ThemeGalleryScreen(this,3)));
        sliderDefault("Arrondi des coins",ClientSkin.RADIUS);slider("Arrondi des coins","De cases carrées à des contours plus doux",()->s().radius,0,12," px",v->{s().radius=(int)Math.round(v);InterfaceTheme.save();});
        toggle("Icônes des modules","Conserver les modèles et textures des objets dans le hub",()->s().icons,()->{s().icons=!s().icons;InterfaceTheme.save();});
        toggle("Descriptions des modules","Afficher l’aide sous le nom de chaque module",()->s().descriptions,()->{s().descriptions=!s().descriptions;InterfaceTheme.save();});
        group("Lisibilité","Ajustez la taille des menus et la netteté du texte. L’échelle des menus est indépendante du HUD.");
        toggle("Texte lissé dans les menus","Police haute résolution pour l’interface ; les noms et glyphes du serveur sont conservés",()->s().smoothText,()->{s().smoothText=!s().smoothText;InterfaceTheme.save();});
        sliderDefault("Taille des menus du mod",100);slider("Taille des menus du mod","Indépendante de Minecraft ; appliquée après relâchement du curseur",()->s().menuScale*100,60,150,"%",v->{s().menuScale=v/100;InterfaceTheme.save();});
        choice("Adaptation des menus","Automatique : suit la résolution ; pixels fixes : taille constante ; Minecraft : suit son échelle",java.util.Arrays.stream(UiOptions.ScaleMode.values()).map(UiOptions.ScaleMode::label).toList(),()->s().menuScaling.ordinal(),i->{s().menuScaling=UiOptions.ScaleMode.values()[i];InterfaceTheme.save();});
        group("HUD","Taille et netteté des informations pendant le jeu. Les réglages individuels de chaque panneau sont conservés.");
        toggle("HUD PvP","En jeu : FPS, débit de minage, coordonnées et gains récents. Désactivez pour afficher tous vos panneaux.",()->kiru.swing.hud.HudLayout.settings.pvpOverlay,()->{kiru.swing.hud.HudLayout.settings.pvpOverlay=!kiru.swing.hud.HudLayout.settings.pvpOverlay;kiru.swing.hud.HudLayout.save();kiru.swing.web.WebHud.invalidate();});
        toggle("HUD haute résolution","Texte net et panneaux compacts ; les objets et glyphes du serveur restent conservés",()->s().webHud,()->{s().webHud=!s().webHud;InterfaceTheme.save();});
        sliderDefault("Taille globale du HUD",100);slider("Taille globale du HUD","Multiplie la taille de tous les panneaux ; leurs réglages individuels sont conservés",()->s().hudScale*100,50,150,"%",v->{s().hudScale=v/100;InterfaceTheme.save();});
        choice("Adaptation du HUD","Choisir si les panneaux suivent Minecraft, la résolution ou une taille fixe en pixels",java.util.Arrays.stream(UiOptions.ScaleMode.values()).map(UiOptions.ScaleMode::label).toList(),()->s().hudScaling.ordinal(),i->{s().hudScaling=UiOptions.ScaleMode.values()[i];InterfaceTheme.save();});
        advancedGroup("Rendu et fenêtres","Compatibilité du moteur d’interface, transparence et assombrissement. Les valeurs par défaut conviennent à la plupart des configurations.");
        toggle("Interface haute résolution","Nouveaux menus sur Windows 64 bits ; les autres plateformes gardent le rendu habituel",()->s().webUi,()->{s().webUi=!s().webUi;InterfaceTheme.save();});
        toggle("Infobulles soignées","Marges, icône de l’objet, apparition douce et placement adapté",()->s().styledTooltips,()->{s().styledTooltips=!s().styledTooltips;InterfaceTheme.save();});
        sliderDefault("Opacité des fenêtres",100);slider("Opacité des fenêtres","Les éléments et les textes restent visibles",()->s().opacity*100,15,100,"%",v->{s().opacity=v/100;InterfaceTheme.save();});
        sliderDefault("Assombrissement du jeu",65);slider("Assombrissement du jeu","Luminosité du monde derrière les menus",()->s().dim*100,0,100,"%",v->{s().dim=v/100;InterfaceTheme.save();});
        toggle("Animations de l’interface","Activer ou désactiver tous les effets de mouvement des menus",()->s().animations,()->{s().animations=!s().animations;InterfaceTheme.save();});
        info("Police et icônes du serveur","La police du pack, les glyphes et les modèles d’objets sont conservés",()->"Pack actif");
        group("Mouvement","Choisissez les effets visuels que vous souhaitez. Désactiver les animations n’affecte pas les commandes.");
        toggle("Défilement fluide","Les listes défilent en douceur, sans saut de page",()->s().smoothScrolling,()->{s().smoothScrolling=!s().smoothScrolling;InterfaceTheme.save();});
        sliderDefault("Durée du défilement",180);slider("Durée du défilement","Vitesse de stabilisation après un mouvement de molette",()->s().scrollMillis,60,350," ms",v->{s().scrollMillis=(int)Math.round(v);InterfaceTheme.save();});
        toggle("Redimensionnement du HUD","Ajuster progressivement les panneaux lorsque leur contenu change",()->s().hudResize,()->{s().hudResize=!s().hudResize;InterfaceTheme.save();});
        toggle("Surfaces adoucies","Ombres légères et contours discrets dans les menus",()->s().softSurfaces,()->{s().softSurfaces=!s().softSurfaces;InterfaceTheme.save();});
        toggle("Transitions des menus","Ouverture, fermeture et navigation entre les écrans",()->s().menuAnimations,()->{s().menuAnimations=!s().menuAnimations;InterfaceTheme.save();});
        choice("Effet de transition","Fondu discret, glissement doux ou léger zoom",java.util.List.of("Fondu","Glissement","Zoom"),()->s().motion.ordinal(),i->{s().motion=UiOptions.Motion.values()[i];InterfaceTheme.save();});
        advancedGroup("Animations avancées","Réglages fins des durées. Ils ne sont pas nécessaires pour utiliser les modules.");
        sliderDefault("Durée d’ouverture",170);slider("Durée d’ouverture","Les commandes restent immédiatement disponibles",()->s().openMillis,60,400," ms",v->{s().openMillis=(int)Math.round(v);InterfaceTheme.save();});
        sliderDefault("Durée de fermeture",120);slider("Durée de fermeture","Effet visuel uniquement : le menu se ferme dès l’appui",()->s().closeMillis,60,300," ms",v->{s().closeMillis=(int)Math.round(v);InterfaceTheme.save();});
        sliderDefault("Durée de navigation",150);slider("Durée de navigation","Changement de menu, de rubrique ou de page",()->s().switchMillis,60,350," ms",v->{s().switchMillis=(int)Math.round(v);InterfaceTheme.save();});
        toggle("Animations des commandes","Survols, sélections et interrupteurs",()->s().controlAnimations,()->{s().controlAnimations=!s().controlAnimations;InterfaceTheme.save();});
        sliderDefault("Durée des commandes",120);slider("Durée des commandes","Vitesse des petits effets de l’interface",()->s().controlMillis,60,250," ms",v->{s().controlMillis=(int)Math.round(v);InterfaceTheme.save();});
        group("Mises à jour","Choisissez le canal et vérifiez les nouvelles versions. Aucun téléchargement ne démarre sans votre accord.");
        action("Catalogue des extensions","Installer des modules, thèmes et HUD approuvés sans redémarrage",()->"Parcourir",()->minecraft.gui.setScreen(new kiru.swing.addons.AddonsScreen(this)));
        toggle("Mode développeur","Proposer aussi les mises à jour bêta ; désactivé : versions stables uniquement",()->kiru.swing.update.AutoUpdater.settings().developerMode,()->{var updates=kiru.swing.update.AutoUpdater.settings();updates.developerMode=!updates.developerMode;kiru.swing.modules.ModuleSettings.save();kiru.swing.update.AutoUpdater.channelChanged();});
        action("Notes de version","Nouveautés, améliorations et correctifs de chaque version",()->"Consulter",()->minecraft.gui.setScreen(new kiru.swing.update.PatchNotesScreen(this)));
        toggle("Vérifier les mises à jour au lancement","Demande votre accord avant de télécharger ; installation à la fermeture du jeu",()->kiru.swing.update.AutoUpdater.settings().checkAtStartup,()->{var updates=kiru.swing.update.AutoUpdater.settings();updates.checkAtStartup=!updates.checkAtStartup;kiru.swing.modules.ModuleSettings.save();});
        action("Mises à jour du client","Rechercher une version compatible sur le dépôt officiel",()->"Vérifier",()->{kiru.swing.update.AutoUpdater.check();minecraft.gui.setScreen(new kiru.swing.update.UpdateScreen(this));});
        group("Commandes et aide","Raccourcis, boutons d’inventaire et documentation restent accessibles ici.");
        action("Wiki Minerite","Wiki communautaire en ligne et fiches disponibles hors ligne",()->"Consulter",()->kiru.swing.wiki.WikiBrowserScreen.open(this));
        action("Boutons d’inventaire","Position, style, icône et commande de chaque bouton",()->"Personnaliser",()->minecraft.gui.setScreen(new kiru.swing.menus.InventoryButtonsSettingsScreen(this)));
        action("Raccourcis","Modifier les touches sans ouvrir les options de Minecraft",()->"Ouvrir",()->minecraft.gui.setScreen(new kiru.swing.modules.KeybindScreen(this)));
        action("Assistant de configuration","Revoir le thème, la disposition du HUD et les modules",()->"Ouvrir",()->minecraft.gui.setScreen(new FirstLaunchScreen(this)));
        action("Guide de prise en main","Fonctionnement des outils, du HUD et des menus du serveur",()->"Lire",()->minecraft.gui.setScreen(new kiru.swing.modules.CompanionGuideScreen(this)));
        group("Par module","Personnalisez chaque module séparément : favoris, nom, icône, description et HUD.");
        for(String id:kiru.swing.modules.ModuleCatalog.ORDER)
            action(kiru.swing.modules.ModuleCatalog.name(id),"Nom, icône, description, favoris et panneaux HUD",()->s().module(id).favourite?"Favori":"Personnaliser",()->minecraft.gui.setScreen(new ModuleOptionsScreen(id,this)));

    }
    private void confirmReset(){
        var prompt = net.minecraft.network.chat.Component.literal("Rétablir l’apparence ?");
        var detail = net.minecraft.network.chat.Component.literal("Les menus retrouveront leurs réglages initiaux. Vos modules et leurs favoris seront conservés.");
        minecraft.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(confirmed->{
            if(confirmed){
                var data=kiru.swing.modules.ModuleSettings.data;
                var defaults=new UiOptions();
                defaults.modules=data.interfaceUi.modules;
                data.interfaceUi=defaults;
                InterfaceTheme.apply();
                kiru.swing.modules.ModuleSettings.save();
                message="Apparence rétablie";
            }
            minecraft.gui.setScreen(this);
        },prompt,detail,net.minecraft.network.chat.Component.literal("Rétablir"),net.minecraft.network.chat.Component.literal("Annuler")));
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
