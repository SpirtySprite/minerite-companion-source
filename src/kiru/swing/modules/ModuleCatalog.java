package kiru.swing.modules;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;


public final class ModuleCatalog {
    public static final String[] CATEGORIES={"Tous", "Minage", "Affichage", "Apparence", "Interfaces", "Commandes", "Extensions"};
    public static final List<String> ORDER=List.of("session","objectives","crafting","alerts","auto","autotnt","oresweep","counters",
        "bps","fps","staff","coordinates","inventory","playerstatus","nameplates","studio","textures","rarity","overlay","crosshair","zoom","perspective","motionblur",
        "textrules","chat","inventoryStyle","hotbar","tab","servermenus","frontmenus","wheel","cameralock","noel","crates","atlas","borders","petstudio","quiettnt");
    public static String name(String id){if(id.startsWith("java:")){var module=kiru.swing.addons.JavaAddons.module(id);return module==null?id:module.definition.name();}if(id.startsWith("addon:")){var module=kiru.swing.addons.AddonManager.module(id);return module==null?id:module.name;}return switch(id){
        case "noel"->"Calendrier de Noël";case "session"->"Session de minage";case "objectives"->"Objectifs d’évolution";case "crafting"->"Calculateur de fabrication";case "alerts"->"Alertes de minerais";
        case "staff"->"Staff en ligne";case "bps"->"BPS";case "counters"->"Compteurs du serveur";case "fps"->"FPS";case "coordinates"->"Coordonnées";case "inventory"->"Aperçu de l’inventaire";
        case "studio"->"Atelier de pioches";case "textures"->"Textures des minerais";case "rarity"->"Bordures de rareté";case "overlay"->"Surbrillance des blocs";
        case "perspective"->"Perspective libre";case "motionblur"->"Motion Blur";
        case "textrules"->"Remplacement de texte";
        case "quiettnt"->"TNT discrète";case "atlas"->"Atlas radar";case "borders"->"Bordures de chunks";case "petstudio"->"Pet Studio";
        case "crates"->"Aura de coffres";
        case "playerstatus"->"\u00c9tat du joueur";case "nameplates"->"Noms des joueurs";case "zoom"->"Zoom";case "crosshair"->"Viseur";case "chat"->"Tchat";case "inventoryStyle"->"Inventaire";case "hotbar"->"Barre d’accès rapide";case "tab"->"Liste des joueurs";case "servermenus"->"Menus du serveur";case "frontmenus"->"Accueil et serveurs";
        case "wheel"->"Roue de commandes";case "autotnt"->"Pose automatique de TNT";case "auto"->"Minage automatique";case "oresweep"->"Collecte en tunnel";case "cameralock"->"Verrouillage de la caméra";default->id;
    };}
    public static List<kiru.swing.hud.HudLayout.Widget> widgets(String id){return switch(id){
        case "crates"->List.of(kiru.swing.hud.HudLayout.Widget.CRATE_LOOT);
        case "staff"->List.of(kiru.swing.hud.HudLayout.Widget.STAFF);
        case "bps"->List.of(kiru.swing.hud.HudLayout.Widget.BPS);case "session"->List.of(kiru.swing.hud.HudLayout.Widget.SESSION);case "objectives"->List.of(kiru.swing.hud.HudLayout.Widget.OBJECTIVES);
        case "crafting"->List.of(kiru.swing.hud.HudLayout.Widget.CRAFT);case "alerts"->List.of(kiru.swing.hud.HudLayout.Widget.ALERTS);
        case "counters"->List.of(kiru.swing.hud.HudLayout.Widget.BALANCE,kiru.swing.hud.HudLayout.Widget.GEMS,kiru.swing.hud.HudLayout.Widget.PRESTIGE);
        case "playerstatus"->List.of(kiru.swing.hud.HudLayout.Widget.STATUS);case "fps"->List.of(kiru.swing.hud.HudLayout.Widget.FPS);case "coordinates"->List.of(kiru.swing.hud.HudLayout.Widget.COORDINATES);case "inventory"->List.of(kiru.swing.hud.HudLayout.Widget.INVENTORY);default->List.of();
    };}
    public static String widgetName(kiru.swing.hud.HudLayout.Widget widget){return switch(widget){
        case SESSION->"Session de minage";case OBJECTIVES->"Objectifs de pioche";case CRAFT->"Objectif de fabrication";case ALERTS->"Alertes de minerais";
        case BALANCE->"Solde";case GEMS->"Gemmes";case PRESTIGE->"Prestige";case CRATE_LOOT->"Butin des coffres";case STAFF->"Staff en ligne";case BPS->"Blocs par seconde";case FPS->"FPS";case COORDINATES->"Coordonnées";case INVENTORY->"Aperçu d’inventaire";case STATUS->"État du joueur";
    };}
    public static String category(String id){if(id.startsWith("addon:")||id.startsWith("java:"))return "Extensions";return switch(id){
        case "bps","session","objectives","crafting","alerts","auto","autotnt","oresweep" -> "Minage";
        case "quiettnt","atlas","borders","noel","counters","fps","staff","coordinates","inventory","playerstatus" -> "Affichage";
        case "petstudio","studio","textures","rarity","overlay","crosshair","zoom","nameplates","perspective","motionblur","textrules" -> "Apparence";
        case "chat","inventoryStyle","hotbar","tab","servermenus","frontmenus" -> "Interfaces";
        default -> "Commandes";
    };}
    public static String normalize(String value){return Normalizer.normalize(value,Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "").toLowerCase(Locale.FRANCE).strip();}
    public static boolean matches(String query,String... values){
        String haystack=normalize(String.join(" ",values));
        return java.util.Arrays.stream(normalize(query).split("\\s+")).allMatch(haystack::contains);
    }
    private ModuleCatalog(){}
}
