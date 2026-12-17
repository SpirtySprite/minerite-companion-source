package kiru.swing.hud;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import kiru.swing.modules.ModuleControls;
import kiru.swing.modules.StaffPresence;
import kiru.swing.modules.StaffWatch;

public final class StaffSettingsScreen extends SettingsScreen {
    private static final List<Integer> INTERVALS=List.of(30,60,120);
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM").withZone(ZoneId.systemDefault());
    private static final String HINT="3 à 16 caractères · lettres, chiffres et _";
    private String draft="", confirmRemoval="";

    public StaffSettingsScreen() { super("Staff en ligne","Minerite · Heures locales de première et dernière observation"); }
    @Override protected void describe() {
        var settings=HudLayout.settings;
        var names=StaffWatch.names();
        group("Joueurs suivis");
        if (!inWorkbench()) toggle("Afficher le staff","Activer le suivi sur Minerite",()->ModuleControls.enabled("staff"),()->ModuleControls.toggle("staff"));
        field("Pseudo Minecraft",HINT,()->draft,value->draft=value);
        identifyRow("staffName");
        action("Ajouter au suivi","Suivre ce joueur dans le HUD et l’historique de ce profil",()->"Ajouter",this::addPlayer);
        identifyRow("staffAdd");
        for (int i=names.size()-1;i>=StaffPresence.NAMES.size();i--) {
            String name=names.get(i);
            var row=StaffWatch.get(i);
            String help=detail(row)+(row.last()==0?"":" · Vu le "+stamp(row.last()));
            action("@"+name,name.equals(confirmRemoval)?"Retirer du HUD et conserver l’historique local ?":help,
                    ()->name.equals(confirmRemoval)?"Confirmer":"Retirer",()->removePlayer(name));
            identifyRow("staffRemove");
        }
        for (int i=0;i<StaffPresence.NAMES.size();i++) {
            int index=i;
            info("@"+names.get(i),"Liste par défaut · Dernière observation locale",()->{
                var row=StaffWatch.get(index);
                return row.last()==0?"Inconnu":stamp(row.last());
            });
            identifyRow("staffDefault");
        }
        group("Suivi");
        toggle("Suggestions de /msg","Interroger les suggestions pour les noms absents, sans écrire dans le tchat ni envoyer de message",
                ()->settings.staffSuggestions,()->{settings.staffSuggestions=!settings.staffSuggestions;HudLayout.save();});
        choice("Intervalle minimal","Le délai par joueur peut augmenter avec la liste. Les requêtes s’arrêtent quand le tchat est ouvert.",
                List.of("30 s","1 min","2 min"),()->INTERVALS.indexOf(settings.staffInterval),
                choice->{settings.staffInterval=INTERVALS.get(choice);HudLayout.save();});
        action("Historique du staff","Revoir les apparitions et les passages en mode spectateur sur cet appareil",()->"Consulter",
                ()->minecraft.gui.setScreen(new History()));
        action("Position et taille","Déplacer le panneau et régler son échelle",()->"Éditer le HUD",
                ()->minecraft.gui.setScreen(new HudEditor(HudLayout.Widget.STAFF,this)));
        group("Lecture du HUD");
        info("Depuis","Début de la présence ou du mode observé dans la liste du serveur",()->"En ligne");
        info("/msg","Nom proposé par le serveur. Cette suggestion seule ne confirme ni la connexion ni le mode de jeu.",()->"Indice");
        info("Vu","Dernière observation. Un joueur masqué peut rester invisible aux deux vérifications.",()->"Non confirmé");
    }

    @Override protected boolean submitTextField() {
        addPlayer();
        return true;
    }
    private void addPlayer() {
        confirmRemoval="";
        String name=draft.strip();
        switch (StaffWatch.add(name)) {
            case ADDED -> {
                draft="";
                message=name+" ajouté au suivi.";
            }
            case DUPLICATE -> message="Ce pseudo est déjà suivi.";
            case INVALID -> message="Pseudo invalide. "+HINT;
        }
    }
    private void removePlayer(String name) {
        if (!name.equals(confirmRemoval)) {
            confirmRemoval=name;
            message="Confirmez le retrait de "+name+".";
            return;
        }
        confirmRemoval="";
        if (StaffWatch.remove(name)) message=name+" retiré du suivi.";
    }

    private static String stamp(long time) {
        var value=Instant.ofEpochMilli(time);
        return DATE.format(value)+" · "+CLOCK.format(value);
    }
    private static String detail(StaffPresence.Observation item) {
        return switch (item.source()) {
            case UNKNOWN -> "Non confirmé";
            case ROSTER -> item.spectator()?"Spectateur":"En ligne";
            case SUGGESTED -> "Suggestion de /msg";
        };
    }

    private static final class History extends SettingsScreen {
        private boolean confirm;
        History(){super("Historique du staff","Horaires observés sur ce PC · "+ZoneId.systemDefault());}
        @Override protected void describe() {
            var history=StaffWatch.history();
            group("Observations");
            action("Effacer l’historique","100 périodes au maximum sur les 7 derniers jours, conservées localement",
                    ()->confirm?"Confirmer":"Effacer",()->{
                        if (confirm) StaffWatch.clearHistory();
                        confirm=!confirm;
                    });
            var names=StaffWatch.names();
            for (int i=0;i<names.size();i++) {
                int index=i;
                info("@"+names.get(i),"État actuel et début de la période observée",()->{
                    var item=StaffWatch.get(index);
                    return detail(item)+(item.first()>0?" · "+CLOCK.format(Instant.ofEpochMilli(item.first())):"");
                });
            }
            if (history.isEmpty()) info("Aucune période terminée","Les changements de présence et de mode apparaîtront ici.",()->"");
            for (var item:history) {
                String start=stamp(item.first());
                String end=stamp(item.last());
                info(item.name()+" · "+detail(item),"Première observation le "+start,
                        ()->start.equals(end)?"Observation unique":"Vu le "+end);
            }
        }
    }
}
