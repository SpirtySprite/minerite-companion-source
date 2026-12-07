package kiru.swing.appearance;

import com.mojang.blaze3d.platform.InputConstants;
import java.awt.Color;
import java.util.Locale;
import java.util.function.Consumer;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import kiru.swing.web.WebUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ColourPickerScreen extends Screen {
    private final Screen parent;
    private final Consumer<String> complete;
    private float hue, saturation, brightness;
    private int x, y, w, h, pickerX, pickerY, pickerW, pickerH, drag;
    private EditBox hexField;
    private StatsScreen.FlatButton apply;
    private boolean syncing;

    public ColourPickerScreen(Screen parent, String hex, Consumer<String> complete) {
        super(kiru.swing.i18n.FrenchUI.component("Choose colour"));
        this.parent = parent;
        this.complete = complete;
        readHex(OreStyle.hex(hex, "555555"));
    }

    private boolean readHex(String text) {
        if (!text.matches("#?[a-fA-F0-9]{6}")) return false;
        int rgb = Integer.parseInt(text.replace("#", ""), 16);
        float[] hsv = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
        return true;
    }

    private String hex() {
        return String.format(Locale.ROOT, "%06X", Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF);
    }

    @Override protected void init() {
        w = Math.min(430, width - 20);
        h = Math.min(330, height - 20);
        x = (width - w) / 2;
        y = (height - h) / 2;
        pickerX = x + 16;
        pickerY = y + 57;
        pickerW = Math.max(1, w - 105);
        pickerH = Math.max(1, h - 125);
        hexField = addRenderableWidget(new EditBox(font, x + w - 79, pickerY + 66, 64, 20, Component.literal("Code hexadécimal")));
        hexField.setMaxLength(7);
        hexField.setValue(hex());
        apply = addRenderableWidget(new StatsScreen.FlatButton(x + 16, y + h - 30, (w - 40) / 2, "Use colour", this::apply));
        addRenderableWidget(new StatsScreen.FlatButton(x + 24 + (w - 40) / 2, y + h - 30, (w - 40) / 2, "Cancel", this::onClose));
        hexField.setResponder(text -> {
            if (syncing) return;
            apply.active = readHex(text);
            hexField.setTextColor(apply.active ? UiTheme.TEXT : 0xFFE07A70);
        });
    }

    private void apply() {
        complete.accept(hex());
        onClose();
    }

    @Override public void added() {
        super.added();
        WebUi.attach(this, () -> {
            var model = WebUi.page("colour", "Choisir une couleur", "Ajustez la teinte, la saturation et la luminosité.");
            model.addProperty("hue", hue);
            model.addProperty("saturation", saturation);
            model.addProperty("brightness", brightness);
            model.addProperty("hex", hex());
            var footer = new com.google.gson.JsonArray();
            footer.add(WebUi.object("id", "apply", "label", "Utiliser cette couleur"));
            footer.add(WebUi.object("id", "back", "label", "Annuler"));
            model.add("footer", footer);
            return model;
        }, (id, value) -> {
            switch (id) {
                case "back" -> onClose();
                case "apply" -> apply();
                case "hex" -> readHex(value);
                case "hue", "saturation", "brightness" -> {
                    float number;
                    try { number = Float.parseFloat(value); } catch (NumberFormatException invalid) { return; }
                    if (!Float.isFinite(number)) return;
                    number = Math.clamp(number, 0, 1);
                    if (id.equals("hue")) hue = number;
                    else if (id.equals("saturation")) saturation = number;
                    else brightness = number;
                }
            }
        });
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        UiTheme.screen(g, x, y, w, h);
        UiTheme.label(g, "Choose colour", x + 16, y + 15, w - 32, 1.25f, UiTheme.TEXT, true);
        UiTheme.label(g, "Choisissez une nuance ou saisissez son code hexadécimal.", x + 16, y + 36, w - 32, .8f, UiTheme.MUTED, false);
        for (int a = 0; a < pickerW; a += 2) {
            float fraction = a / (float) Math.max(1, pickerW - 1);
            int right = pickerX + Math.min(pickerW, a + 2);
            g.fillGradient(pickerX + a, pickerY, right, pickerY + pickerH, Color.HSBtoRGB(hue, fraction, 1), 0xFF000000);
            g.fill(pickerX + a, pickerY + pickerH + 10, right, pickerY + pickerH + 22, Color.HSBtoRGB(fraction, 1, 1));
        }
        int cx = pickerX + Math.round(saturation * (pickerW - 1)), cy = pickerY + Math.round((1 - brightness) * (pickerH - 1));
        g.outline(cx - 3, cy - 3, 7, 7, 0xFF101010);
        g.outline(cx - 2, cy - 2, 5, 5, 0xFFFFFFFF);
        g.outline(pickerX + Math.round(hue * (pickerW - 1)) - 2, pickerY + pickerH + 8, 5, 16, 0xFFFFFFFF);
        UiTheme.roundedRaw(g, x + w - 79, pickerY, 64, 42, Color.HSBtoRGB(hue, saturation, brightness));
        UiTheme.label(g, "Hexadécimal", x + w - 79, pickerY + 51, 65, .8f, UiTheme.MUTED, false);
        super.extractRenderState(g, mx, my, dt);
    }

    private void pick(double mx, double my) {
        float horizontal = (float) Math.clamp((mx - pickerX) / Math.max(1, pickerW - 1), 0, 1);
        if (drag == 1) {
            saturation = horizontal;
            brightness = 1 - (float) Math.clamp((my - pickerY) / Math.max(1, pickerH - 1), 0, 1);
        } else hue = horizontal;
        syncing = true;
        try { hexField.setValue(hex()); } finally { syncing = false; }
        hexField.setTextColor(UiTheme.TEXT);
        apply.active = true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (super.mouseClicked(event, twice)) return true;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || event.x() < pickerX || event.x() >= pickerX + pickerW) return false;
        if (event.y() >= pickerY && event.y() < pickerY + pickerH) drag = 1;
        else if (event.y() >= pickerY + pickerH + 8 && event.y() < pickerY + pickerH + 24) drag = 2;
        else return false;
        setFocused(null);
        pick(event.x(), event.y());
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (hexField.isFocused() && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
            if (apply.active) apply();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag == 0) return super.mouseDragged(event, dx, dy);
        pick(event.x(), event.y());
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (drag == 0) return super.mouseReleased(event);
        drag = 0;
        return true;
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
