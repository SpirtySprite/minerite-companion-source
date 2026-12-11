package kiru.swing.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import kiru.swing.addons.NativeAddonManager;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.ui.ClientBrand;
import kiru.swing.ui.ClientSkin;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class UpdateScreen extends Screen {
    private final Screen parent;
    private FlatButton action, back;
    private int x, y, w, h;

    public UpdateScreen(Screen parent) {
        super(Component.literal("Mise à jour de " + ClientBrand.name()));
        this.parent = parent;
    }
    @Override protected void init() {
        w = Math.min(420, width - ClientSkin.PAD * 2);
        h = Math.min(196, height - ClientSkin.PAD * 2);
        x = (width - w) / 2;
        y = (height - h) / 2;
        int buttonWidth = (w - ClientSkin.PAD * 2 - ClientSkin.GAP) / 2;
        int bottom = y + h - 32;
        action = addRenderableWidget(new FlatButton(x + ClientSkin.PAD, bottom, buttonWidth, "Mettre à jour", this::act));
        back = addRenderableWidget(new FlatButton(x + w - ClientSkin.PAD - buttonWidth, bottom, buttonWidth, "Retour", this::onClose));
        addRenderableWidget(new FlatButton(x + ClientSkin.PAD, bottom - 27, buttonWidth, "Notes de version", this::notes));
        syncControls();
        WebUi.attach(this, this::webModel, (id, value) -> {
            switch(id) {
                case "accept", "retry" -> act();
                case "notes" -> notes();
                case "back" -> onClose();
            }
        });
    }
    private void notes() { minecraft.gui.setScreen(new PatchNotesScreen(this)); }
    private void act() {
        switch(AutoUpdater.state()) {
            case FAILED, IDLE -> AutoUpdater.check();
            case AVAILABLE -> { if (!NativeAddonManager.busyOrPending()) AutoUpdater.accept(); }
        }
    }
    private boolean retry() { return AutoUpdater.state() == AutoUpdater.State.FAILED || AutoUpdater.state() == AutoUpdater.State.IDLE; }
    private boolean available() { return AutoUpdater.state() == AutoUpdater.State.AVAILABLE; }
    private String status() {
        return switch (AutoUpdater.state()) {
            case AVAILABLE -> "Une mise à jour est disponible";
            case DOWNLOADING -> "Téléchargement en cours";
            case READY -> "Mise à jour prête";
            case CURRENT -> "Votre version est à jour";
            case FAILED -> "La vérification a échoué";
            case DEVELOPMENT -> "Version de développement";
            case CHECKING -> "Recherche de mises à jour…";
            case IDLE -> "Vérifier la version installée";
        };
    }
    private String detail() {
        return switch(AutoUpdater.state()) {
            case AVAILABLE -> NativeAddonManager.busyOrPending() ? "Terminez l’installation en cours dans Extensions." : "La version téléchargée sera installée à la fermeture du jeu.";
            case DOWNLOADING -> Math.round(AutoUpdater.progress() * 100) + " % · Vous pouvez continuer à jouer.";
            case READY -> "La nouvelle version sera installée à la fermeture du jeu.";
            case CURRENT -> "Vous utilisez la dernière version de ce canal.";
            case FAILED -> "Réessayez lorsque le service sera disponible.";
            case DEVELOPMENT -> "Les mises à jour automatiques concernent les versions installées.";
            case IDLE, CHECKING -> "Recherche d’une version compatible avec votre installation.";
        };
    }
    private String version() {
        var candidate = AutoUpdater.candidate();
        return candidate == null ? AutoUpdater.current() : AutoUpdater.current() + " → " + candidate.version();
    }
    private void syncControls() {
        action.visible = available() || retry();
        action.active = retry() || (available() && !NativeAddonManager.busyOrPending());
        action.setMessage(Component.literal(retry() ? "Vérifier" : "Mettre à jour"));
        back.setMessage(Component.literal(available() ? "Plus tard" : "Retour"));
    }
    @Override public void tick() { syncControls(); }
    private JsonObject webModel() {
        var model = WebUi.page("settings", getTitle().getString(), status());
        model.addProperty("section", ClientBrand.name());
        var rows = new JsonArray();
        rows.add(WebUi.object("id","version","type","info","label","Version","value",version()));
        rows.add(WebUi.object("id","state","type","info","label",status(),"help",detail(),"value",""));
        model.add("rows",rows);
        var footer = new JsonArray();
        if (available() || retry()) footer.add(WebUi.object("id",retry() ? "retry" : "accept","label",retry() ? "Vérifier" : "Mettre à jour","disabled",available() && NativeAddonManager.busyOrPending()));
        footer.add(WebUi.object("id","notes","label","Notes de version"));
        footer.add(WebUi.object("id","back","label",available() ? "Plus tard" : "Retour"));
        model.add("footer",footer);
        return model;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        UiTheme.screen(g,x,y,w,h);
        int left = x + ClientSkin.PAD, content = w - ClientSkin.PAD * 2;
        UiTheme.label(g,getTitle().getString(),left,y+12,content,1.15f,UiTheme.TEXT,true);
        UiTheme.rule(g,left,y+34,content);
        UiTheme.label(g,status(),left,y+45,content,.95f,UiTheme.TEXT,true);
        UiTheme.label(g,"Version " + version(),left,y+65,content,.78f,UiTheme.ACCENT,false);
        UiTheme.label(g,detail(),left,y+83,content,.8f,UiTheme.MUTED,false);
        if (AutoUpdater.state() == AutoUpdater.State.DOWNLOADING) {
            UiTheme.rounded(g,left,y+101,content,3,ClientSkin.RAISED);
            UiTheme.rounded(g,left,y+101,(int)(content * AutoUpdater.progress()),3,UiTheme.ACCENT);
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public void onClose() { AutoUpdater.later(); minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
