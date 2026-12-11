package kiru.swing.modules;

public final class NoelScreen extends kiru.swing.hud.SettingsScreen {
    public NoelScreen(){super("Calendrier de Noël","Hologrammes Jour 1 à Jour 24 · codes mémorisés dans /noel");}
    @Override protected void describe(){
        group("Détection");
        toggle("Activé","Repérer les hologrammes chargés, même derrière les murs",NoelCalendar::enabled,
            ()->NoelCalendar.enabled(!NoelCalendar.settings().enabled));
        info("Exploration","Approchez les zones pour charger les hologrammes",()->"Détection toutes les 0,1 s");
        info("Repères mémorisés","Conservés quand les entités se déchargent ; effacés en changeant de monde",()->"24 jours maximum");
        group("Codes découverts");
        for(int day=1;day<=24;day++){
            int selected=day;
            info("Jour "+day,"Code mémorisé pour ce serveur et cette année",()->NoelCalendar.codes().getOrDefault(selected,"À découvrir"));
        }
    }
}
