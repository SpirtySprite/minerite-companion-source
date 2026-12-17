package kiru.swing.ui;

import java.text.Normalizer;
import java.util.*;

/** Chooses a short first view without changing, copying or persisting module settings. */
public final class ModuleSettingsPresentation {
    public record Setting(String label, boolean information, boolean advanced) {}
    public static List<String> preferred(String id){return switch(id){
        case "auto"->List.of("Démarrer le minage","Pioche en main","État actuel","Arrêter le minage","Zone de minage","Raccourci de démarrage");
        case "oresweep"->List.of("Minerais ciblés","Collecte en tunnel","Grappin","Portée du grappin","État","Raccourci");
        case "autotnt"->List.of("Pose automatique","État","Réapprovisionnement","Raccourci");
        case "zoom"->List.of("Grossissement initial","Raccourci","Ajuster avec la molette","Adapter la sensibilité","Mémoriser le grossissement");
        case "perspective"->List.of("Raccourci","Distance","Traverser les blocs","Sensibilité","Inverser l’axe vertical");
        case "motionblur"->List.of("Style","Intensité","Déplacements","Qualité","Rayon maximal");
        case "textrules"->List.of("Texte à chercher","Remplacer par","Enregistrer la règle","Codes couleur");
        case "staff"->List.of("Pseudo Minecraft","Ajouter au suivi","Suggestions de /msg","Intervalle minimal","Historique du staff","Position et taille");
        case "inventoryStyle"->List.of("Aperçu interactif des shulkers","Raccourci des shulkers","Boutons d’inventaire","Catalogue de recettes","Inventaire personnalisé");
        case "crosshair"->List.of("Forme","Couleur","Longueur","Épaisseur","Écart","Point central");
        case "overlay"->List.of("Overlay style","Border colour","Border opacity","Fill opacity","Only while mining","Colour mode");
        case "cameralock"->List.of("Direction horizontale","Inclinaison verticale","Capturer la vue actuelle","Utiliser les angles enregistrés");
        case "coordinates"->List.of("Taille du panneau","Opacité du fond","Decimal coordinates","Yaw and pitch","Facing direction","Position and scale");
        case "session"->List.of("Revenu horaire","Objets affichés","Sessions et historique","Taille du panneau","Opacité du fond");
        case "wheel"->List.of("Modifier les 8 commandes","Enable command wheel");
        default->List.of("Taille du panneau","Opacité du fond","Raccourci","Couleur","Position and scale","Options détaillées");
    };}
    public static List<Integer> choose(List<Setting> settings,List<String> preferred){
        var result=new ArrayList<Integer>();var names=new HashSet<String>();
        for(String label:preferred)for(int i=0;i<settings.size();i++)if(normalize(label).equals(normalize(settings.get(i).label()))){
            if(names.add(normalize(settings.get(i).label())))result.add(i);break;
        }
        if(result.size()>=Math.min(3,preferred.size())&&!result.isEmpty())return List.copyOf(result.subList(0,Math.min(6,result.size())));
        for(int i=0;i<settings.size()&&result.size()<6;i++){
            var setting=settings.get(i);if(setting.information()||setting.advanced()||names.contains(normalize(setting.label())))continue;
            String name=normalize(setting.label());if(Set.of("activer le module","active","enabled","activer le zoom","viseur personnalise").contains(name))continue;
            names.add(name);result.add(i);
        }
        if(result.isEmpty()&&!settings.isEmpty())result.add(0);
        return List.copyOf(result.subList(0,Math.min(6,result.size())));
    }
    private static String normalize(String text){return Normalizer.normalize(text,Normalizer.Form.NFD).replaceAll("\\p{M}+","").strip().toLowerCase(Locale.ROOT);}
    private ModuleSettingsPresentation(){}
}
