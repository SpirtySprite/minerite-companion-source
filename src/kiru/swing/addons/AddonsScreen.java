package kiru.swing.addons;

import kiru.swing.ui.ClientBrand;

import com.google.gson.JsonPrimitive;
import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class AddonsScreen extends SettingsScreen {
    private final Screen parent;
    private String search = "", filter = "Toutes";
    private long revision = AddonManager.revision;
    public AddonsScreen(Screen parent) { super("Extensions", "Lua à chaud · Java au démarrage"); this.parent = parent; }
    public static SettingsScreen forAddon(Screen parent,String id){var item=AddonManager.find(id);return item==null?null:new Details(parent,item);}
    public static void details(Screen parent,String id){var screen=forAddon(parent,id);if(screen!=null)net.minecraft.client.Minecraft.getInstance().gui.setScreen(screen);}
    @Override protected String backLabel() { return "Retour"; }
    @Override protected String defaultStatus() { return AddonManager.status; }
    @Override public void tick() { if (revision != AddonManager.revision) { revision = AddonManager.revision; rebuildWidgets(); } }
    @Override protected void describe() {
        group("Catalogue");
        if (!AddonManager.allowed()) info("Extensions désactivées par l’administrateur", kiru.swing.modules.RemoteModules.reason("addons"), () -> "Indisponible");
        action("Rechercher et filtrer", "Nom, auteur, description et catégorie", () -> search.isBlank() && filter.equals("Toutes") ? "Toutes les extensions" : "Filtres actifs", () -> minecraft.gui.setScreen(new Filters(this)));
        for (var entry : AddonManager.available()) {
            var manifest = entry.manifest(); var item = AddonManager.find(manifest.id());
            String category=manifest.permissions().contains("appearance")?"Apparence":manifest.permissions().contains("hud")?"HUD":manifest.permissions().contains("screens")?"Interfaces":"Autres";
            if(!filter.equals("Toutes")&&!filter.equals(category)||!kiru.swing.modules.ModuleCatalog.matches(search,manifest.name(),manifest.author(),manifest.description()))continue;
            String installed = item == null ? "Installer" : item.pack.hash().equals(entry.sha256()) ? "Installée" : "Mettre à jour";
            action(manifest.name(), manifest.description() + " · " + manifest.author() + " · " + manifest.version(), () -> installed, () -> minecraft.gui.setScreen(new Review(this, entry)));
        }
        if (AddonManager.available().isEmpty()) info("Aucune extension compatible disponible", "Minecraft " + kiru.swing.MinecraftTarget.VERSION + " · vous pouvez réessayer plus tard", () -> "Catalogue");
        action("Actualiser le catalogue", "Vérifier les publications et les retraits d’approbation", () -> AddonManager.busy() ? "En cours…" : "Actualiser", AddonManager::refresh);
        group("Installées");
        for (var item : AddonManager.installed()) action(item.pack.manifest().name(), item.pack.manifest().description(), () -> item.runtime != null && item.runtime.running() ? "Active" : item.enabled ? "Erreur / bloquée" : "Désactivée", () -> minecraft.gui.setScreen(new Details(this, item)));
        if (AddonManager.installed().isEmpty()) info("Aucune extension installée", "Les extensions s’ajoutent depuis le catalogue", () -> "");
        group("Java");
        action("Catalogue Java communautaire", "Modules, HUD, thèmes et dispositions approuvés", () -> kiru.swing.addons.NativeAddonManager.checking()?"Chargement…":"Parcourir", () -> minecraft.gui.setScreen(new NativeAddonsScreen(this,false)));
        if(!NativeAddonManager.updates().isEmpty())action("Mises à jour Java", "Nouvelles versions de vos extensions installées", () -> Integer.toString(NativeAddonManager.updates().size()), () -> minecraft.gui.setScreen(new NativeAddonsScreen(this,true)));
        for(var item:JavaAddons.installed()) action(item.name,item.version+" · installé dans mods/",()->item.error.isEmpty()?"Java · redémarrage requis":item.error,()->JavaAddonScreen.open(this,item.id));
        info("Extensions Java natives", "Les téléchargements confirmés s’installent à la fermeture du jeu", () -> "Redémarrage requis");
        group("Développer");
        info("API de " + ClientBrand.name(), "Lua et Java · modules, événements, HUD, écrans et réglages", () -> "Version " + AddonManifest.API);
        action("Documentation et exemple", "Guide complet, référence et projet de départ", () -> "Site web", () -> net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this, java.net.URI.create(AddonCatalogue.BASE + "developers"), true));
        if (kiru.swing.update.AutoUpdater.settings().developerMode) action("Recharger les projets locaux", "config/minerite-companion/addons/development/<id>/ · code local non approuvé", () -> "Recharger", AddonManager::development);
        else info("Tester une extension locale", "Activez le mode développeur dans Réglages", () -> "Mode développeur");
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    private static final class Filters extends SettingsScreen {
        private final AddonsScreen parent;
        Filters(AddonsScreen parent) { super("Rechercher une extension", "Catalogue approuvé pour votre version de Minecraft"); this.parent = parent; }
        @Override protected String backLabel() { return "Résultats"; }
        @Override protected void describe() {
            group("Filtres");
            field("Recherche", "Nom, auteur ou description", () -> parent.search, value -> parent.search = value);
            action("Catégorie", "Toutes, HUD, Interfaces, Apparence ou Autres", () -> parent.filter, () -> { var filters=java.util.List.of("Toutes","HUD","Interfaces","Apparence","Autres"); parent.filter=filters.get((filters.indexOf(parent.filter)+1)%filters.size()); });
            action("Afficher les résultats", "Appliquer les filtres et revenir au catalogue", () -> "Rechercher", this::onClose);
            action("Effacer les filtres", "Retrouver toutes les extensions compatibles", () -> "Effacer", () -> { parent.search=""; parent.filter="Toutes"; });
        }
        @Override public void onClose() { minecraft.gui.setScreen(parent); }
    }
    private static final class Review extends SettingsScreen {
        private final Screen parent; private final AddonCatalogue.Entry entry;
        Review(Screen parent, AddonCatalogue.Entry entry) { super(entry.manifest().name(), "Version approuvée · " + entry.manifest().version() + " · " + entry.manifest().author()); this.parent = parent; this.entry = entry; }
        @Override protected String backLabel() { return "Retour"; }
        @Override protected void describe() {
            group("Installer");
            info(entry.manifest().name(), entry.manifest().description(), () -> entry.manifest().version());
            for (String permission : entry.manifest().permissions().stream().sorted().toList()) info(permissionName(permission), permissionHelp(permission), () -> "Accès déclaré");
            info("Intégrité du téléchargement", "SHA-256 : " + entry.sha256(), () -> "Vérifiée à l’installation");
            action("Installer et activer", "L’extension prend effet immédiatement, sans redémarrage", () -> AddonManager.busy() ? "En cours…" : "Confirmer", () -> { AddonManager.install(entry); minecraft.gui.setScreen(parent); });
        }
        @Override public void onClose() { minecraft.gui.setScreen(parent); }
    }
    private static final class Details extends SettingsScreen {
        private final Screen parent; private final AddonManager.Installed item;
        Details(Screen parent, AddonManager.Installed item) { super(item.pack.manifest().name(), item.pack.manifest().author() + " · " + item.pack.manifest().version()); this.parent = parent; this.item = item; }
        @Override protected String backLabel() { return "Retour"; }
        @Override protected String defaultStatus() { return item.message.isEmpty() ? "Modifications appliquées immédiatement" : item.message; }
        @Override protected void describe() {
            if(!inWorkbench()){
            group("Extension");
            toggle("Activer l’extension", "Les événements, touches, écrans et éléments HUD s’arrêtent à la désactivation", () -> item.runtime != null && item.runtime.running(), () -> AddonManager.enable(item, item.runtime == null || !item.runtime.running()));
            if (!item.message.isEmpty()) info("Diagnostic", item.message, () -> "À vérifier");
            action("Recharger", "Relancer le script installé ; pour relire un projet local, utilisez Développer", () -> "Recharger", () -> AddonManager.reload(item));
            action("Désinstaller", "Supprimer cette extension ; ses réglages restent disponibles pour une réinstallation", () -> "Supprimer", () -> { AddonManager.remove(item); minecraft.gui.setScreen(parent); });
            }
            if (item.runtime != null) for (var module : item.runtime.modules.values()) {
                if(inWorkbench()&&!scopedModule().equals(AddonManager.moduleId(module)))continue;
                group(module.name);
                toggle("Activer ce module", module.description, module::active, () -> module.enabled(!module.enabled));
                for(var row:module.actions)action(row.label(),row.help(),()->module.active()?"Ouvrir":"Module désactivé",row.action());
                for (var setting : module.settings) switch (setting.type()) {
                    case "boolean" -> toggle(setting.name(), setting.help(), () -> module.value(setting).getAsBoolean(), () -> module.change(setting, new JsonPrimitive(!module.value(setting).getAsBoolean())));
                    case "number" -> slider(setting.name(), setting.help(), () -> module.value(setting).getAsDouble(), setting.min(), setting.max(), "", value -> module.change(setting, new JsonPrimitive(value)));
                    case "text" -> field(setting.name(), setting.help(), () -> module.value(setting).getAsString(), value -> module.change(setting, new JsonPrimitive(value)));
                }
            }
            if(inWorkbench()){
                group("Extension");
                action("Gérer l’extension",item.pack.manifest().name(),()->"Ouvrir",()->details(this,item.pack.manifest().id()));
            }
        }
        @Override public void onClose() { minecraft.gui.setScreen(parent); }
    }
    public static String permissionName(String permission) { return switch (permission) { case "player" -> "Joueur et position"; case "inventory" -> "Contenu de l’inventaire"; case "session" -> "Statistiques de minage"; case "counters" -> "Compteurs du serveur"; case "chat" -> "Messages reçus"; case "commands" -> "Envoi de commandes"; case "appearance" -> "Thème et disposition"; case "hud" -> "Affichage sur le HUD"; case "screens" -> "Écrans personnalisés"; case "keys" -> "Raccourcis clavier"; default -> permission; }; }
    public static String permissionHelp(String permission) { return switch (permission) { case "commands" -> "Peut envoyer des commandes au serveur en votre nom, au maximum une par seconde"; case "chat" -> "Peut lire les messages reçus dans le tchat et la barre d’action"; case "appearance" -> "Applique un préréglage visuel tant que son module est actif"; default -> "L’extension utilise uniquement l’API du client. L’accès direct aux fichiers, au réseau et à Java est bloqué."; }; }
}
