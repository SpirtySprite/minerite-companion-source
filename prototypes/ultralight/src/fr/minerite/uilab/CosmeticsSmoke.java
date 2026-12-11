package fr.minerite.uilab;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import fr.minerite.companion.api.CompanionApi;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import kiru.swing.cosmetics.CosmeticCatalogScreen;
import kiru.swing.cosmetics.LocalCosmetics;
import kiru.swing.cosmetics.WardrobePreviewScreen;
import kiru.swing.cosmetics.WardrobeScreen;
import kiru.swing.modules.ModuleSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public final class CosmeticsSmoke {
    private static final String[] WINGS = {"vitrail", "abyssal", "seraph"};
    private static final double[] SIGNATURE_PEAKS = {.47, .58, .48};
    private enum WingShot { OPEN, SIGNATURE, SETTLE, FOLDED }
    private static WingShot wingShot = WingShot.OPEN;
    private static boolean started, done;
    private static int ticks, age, wingIndex, atEndpoint, detailAge, screenTicks;
    private static Screen expectedScreen;
    private static final AtomicInteger completedCaptures = new AtomicInteger();
    private static volatile Exception captureFailure;
    private static String saved;
    private static Boolean savedPauseOnLostFocus;
    private static JsonObject catalogueOutfit;

    private static Path imagePath(CompanionApi api, String name) {
        return Path.of(System.getProperty("companion.uilab.root"), "build", "cosmetics",
            name + "-" + api.minecraftVersion() + ".png");
    }

    private static void capture(CompanionApi api, String name) {
        net.minecraft.client.Screenshot.takeScreenshot(api.client().gameRenderer.mainRenderTarget(), image -> {
            try {
                var path = imagePath(api, name);
                java.nio.file.Files.createDirectories(path.getParent());
                image.writeToFile(path);
                completedCaptures.incrementAndGet();
            } catch (Exception failure) {
                captureFailure = failure;
            } finally {
                image.close();
            }
        });
    }

    private static void show(CompanionApi api, Screen screen) {
        expectedScreen = screen;
        screenTicks = 0;
        api.client().gui.setScreen(screen);
    }

    private static void compare(BufferedImage a, BufferedImage b, String name) {
        int width = a.getWidth(), height = a.getHeight(), changed = 0, sampled = 0;
        if (b.getWidth() != width || b.getHeight() != height) throw new AssertionError("Viewport changed");
        for (int y = height / 4; y < height * 3 / 4; y += 3) {
            for (int x = width / 5; x < width * 4 / 5; x += 3) {
                int first = a.getRGB(x, y), second = b.getRGB(x, y);
                int difference = 0;
                for (int shift = 0; shift <= 16; shift += 8)
                    difference += Math.abs(((first >> shift) & 255) - ((second >> shift) & 255));
                if (difference > 65) changed++;
                sampled++;
            }
        }
        if (changed < sampled * .003) throw new AssertionError("No visible change in the player area: " + name);
    }

    private static void verifyCaptures(CompanionApi api) throws IOException {
        var back = ImageIO.read(imagePath(api, "disabled-back").toFile());
        for (var wing : WINGS) {
            var open = ImageIO.read(imagePath(api, wing + "-open").toFile());
            var folded = ImageIO.read(imagePath(api, wing + "-folded").toFile());
            compare(open, back, wing + " versus disabled");
            compare(open, folded, wing + " deployed versus folded");
            compare(open, ImageIO.read(imagePath(api, wing + "-signature").toFile()), wing + " signature versus deployed");
        }
        var front = ImageIO.read(imagePath(api, "disabled").toFile());
        for (var piece : new String[]{"meridienne", "pelagie", "accessories-inari", "accessories-astrolabe"}) {
            compare(ImageIO.read(imagePath(api, piece).toFile()), front, piece + " versus disabled");
        }
    }

    private static void captureWings(CompanionApi api) {
        var outfit = LocalCosmetics.settings();
        if (wingShot == WingShot.SIGNATURE) {
            double fraction = LocalCosmetics.signatureFraction();
            if (fraction >= SIGNATURE_PEAKS[wingIndex]) {
                capture(api, WINGS[wingIndex] + "-signature");
                wingShot = WingShot.SETTLE;
            } else if (fraction < 0) {
                // A GUI reset may have hidden the entire one-shot. Replay from the same equipped state.
                LocalCosmetics.playSignature();
            }
            return;
        }
        if (wingShot == WingShot.SETTLE) {
            if (LocalCosmetics.signatureFraction() >= 0) return;
            outfit.wings = "folded";
            wingShot = WingShot.FOLDED;
        }
        boolean folded = wingShot == WingShot.FOLDED;
        if (LocalCosmetics.wingDeployment() != (folded ? 0 : 1)) {
            atEndpoint = 0;
            return;
        }
        // Give the idle clip time to blend in and the entity preview time to draw it.
        if (++atEndpoint < 12) return;
        capture(api, WINGS[wingIndex] + (folded ? "-folded" : "-open"));
        if (folded) {
            if (++wingIndex < WINGS.length) outfit.wingStyle = WINGS[wingIndex];
            outfit.wings = "open";
            wingShot = WingShot.OPEN;
        } else {
            if (!LocalCosmetics.playSignature()) throw new AssertionError("Signature unavailable for " + WINGS[wingIndex]);
            wingShot = WingShot.SIGNATURE;
        }
        atEndpoint = 0;
    }

    private static Button catalogueButton(String label) {
        return expectedScreen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
            .filter(button -> button.visible && button.getMessage().getString().equals(label))
            .findFirst().orElseThrow(() -> new AssertionError("Catalogue button missing: " + label));
    }

    private static void click(AbstractWidget widget) {
        double x = widget.getX() + widget.getWidth() / 2.0, y = widget.getY() + widget.getHeight() / 2.0;
        var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        expectedScreen.mouseMoved(x, y);
        if (!widget.active || !expectedScreen.mouseClicked(event, false))
            throw new AssertionError("Catalogue click failed: " + widget.getMessage().getString());
        expectedScreen.mouseReleased(event);
    }

    private static void searchCatalogue(String query) {
        var search = expectedScreen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
            .findFirst().orElseThrow(() -> new AssertionError("Catalogue search missing"));
        click(search);
        if (expectedScreen.getFocused() != search || !search.isFocused())
            throw new AssertionError("Catalogue search click did not focus the field: " + searchState(search));
        for (int codepoint : query.codePoints().toArray())
            if (!expectedScreen.charTyped(new CharacterEvent(codepoint)))
                throw new AssertionError("Catalogue search rejected U+" + Integer.toHexString(codepoint)
                    + ": " + searchState(search));
        if (!search.getValue().equals(query) || expectedScreen.children().stream()
            .anyMatch(child -> child instanceof Button b && b.getMessage().getString().equals("Corbeau de forge")))
            throw new AssertionError("Catalogue search did not filter the collection: " + searchState(search));
    }

    private static String searchState(EditBox search) {
        var focused = expectedScreen.getFocused();
        return "value='" + search.getValue() + "', fieldFocused=" + search.isFocused()
            + ", focusedWidget=" + (focused == null ? "none" : focused.getClass().getName());
    }

    private static void checkCatalogueOutfit(String companion, boolean equipped) throws IOException {
        var expected = catalogueOutfit.deepCopy();
        expected.addProperty("companionStyle", companion);
        expected.addProperty("braise", equipped);
        if (!expected.equals(new Gson().toJsonTree(LocalCosmetics.settings())))
            throw new AssertionError("Catalogue changed the wrong outfit slots: " + companion);
        ModuleSettings.flush();
        var file = FabricLoader.getInstance().getConfigDir().resolve("kiru-modules.json");
        try (var reader = Files.newBufferedReader(file)) {
            var stored = JsonParser.parseReader(reader).getAsJsonObject().get("localCosmetics");
            if (!expected.equals(stored)) throw new AssertionError("Stored catalogue outfit differs: " + companion);
        }
    }

    private static void restore(CompanionApi api) {
        if (savedPauseOnLostFocus != null) {
            api.client().options.pauseOnLostFocus = savedPauseOnLostFocus;
            api.client().options.save();
        }
        if (saved != null) {
            ModuleSettings.data = new Gson().fromJson(saved, ModuleSettings.Data.class);
            ModuleSettings.save();
            ModuleSettings.flush();
        }
    }

    public static void initialize(CompanionApi api) {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (done || mc.gui.overlay() != null) return;
            try {
                if (captureFailure != null) throw captureFailure;
                if (++ticks > 1800) throw new AssertionError("Cosmetics smoke timed out at wing " + wingIndex);
                if (!started) {
                    if (!(mc.gui.screen() instanceof TitleScreen)) return;
                    started = true;
                    saved = new Gson().toJson(ModuleSettings.data);
                    TestWorld.open(api);
                }
                TestWorld.tick(api);
                if (mc.level == null || mc.player == null) return;
                if (expectedScreen != null && mc.gui.screen() != expectedScreen) {
                    show(api, expectedScreen);
                    return;
                }
                if (expectedScreen != null && ++screenTicks < 5) return;
                var outfit = LocalCosmetics.settings();
                age++;
                if (age == 5) {
                    LocalCosmetics.initialize();
                    if (!LocalCosmetics.error().isEmpty()) throw new AssertionError(LocalCosmetics.error());
                    savedPauseOnLostFocus = mc.options.pauseOnLostFocus;
                    mc.options.pauseOnLostFocus = false;
                    kiru.swing.modules.AutoMining.stop();
                    kiru.swing.modules.SmartMining.enabled(false);
                    outfit.enabled = true;
                    outfit.braise = true;
                    outfit.nocturne = true;
                    outfit.wingStyle = WINGS[0];
                    outfit.companionStyle = "pelagia";
                    outfit.orrery = true;
                    outfit.beltStyle = "orrery";
                    outfit.accessories.clear();
                    outfit.wings = "open";
                    outfit.size = 1;
                    show(api, new WardrobeScreen());
                }
                if (age == 20) capture(api, "wardrobe");
                if (age == 25) show(api, new WardrobePreviewScreen(new WardrobeScreen()));
                if (age == 48) capture(api, "front");
                if (age == 55) show(api, new WardrobePreviewScreen(new WardrobeScreen(), true));
                if (age < 60) return;
                if (wingIndex < WINGS.length) {
                    captureWings(api);
                    return;
                }
                switch (++detailAge) {
                    case 5 -> {
                        outfit.nocturne = false;
                        outfit.braise = false;
                        show(api, new WardrobePreviewScreen(new WardrobeScreen()));
                    }
                    case 15 -> capture(api, "meridienne");
                    case 20 -> { outfit.orrery = false; outfit.braise = true; }
                    case 30 -> capture(api, "pelagie");
                    case 35 -> outfit.enabled = false;
                    case 45 -> capture(api, "disabled");
                    case 50 -> show(api, new WardrobePreviewScreen(new WardrobeScreen(), true));
                    case 60 -> capture(api, "disabled-back");
                    case 65 -> {
                        outfit.enabled = true;
                        outfit.braise = true;
                        outfit.companionStyle = "ember_fox";
                        outfit.orrery = true;
                        outfit.beltStyle = "lantern_belt";
                        outfit.accessories.put("hat", "kitsune_hood");
                        outfit.accessories.put("bandana", "cinder_scarf");
                        outfit.accessories.put("wrists", "tide_cuff");
                        outfit.accessories.put("ankles", "comet_spur");
                        show(api, new WardrobePreviewScreen(new WardrobeScreen()));
                    }
                    case 76 -> capture(api, "accessories-inari");
                    case 80 -> {
                        outfit.accessories.put("hat", "astrolabe_hat");
                        outfit.accessories.put("bandana", "tide_wrap");
                    }
                    case 91 -> capture(api, "accessories-astrolabe");
                    case 95 -> {
                        catalogueOutfit = new Gson().toJsonTree(outfit).getAsJsonObject();
                        ModuleSettings.save();
                        show(api, new CosmeticCatalogScreen(new WardrobeScreen()));
                    }
                    case 105 -> {
                        catalogueButton("Corbeau de forge");
                        capture(api, "catalogue");
                    }
                    case 110 -> searchCatalogue("pelagie");
                    case 114 -> click(catalogueButton("Pélagie"));
                    case 122 -> {
                        checkCatalogueOutfit("ember_fox", true);
                        capture(api, "catalogue-try-on");
                    }
                    case 128 -> {
                        click(catalogueButton("Équiper"));
                        checkCatalogueOutfit("pelagia", true);
                    }
                    case 134 -> capture(api, "catalogue-equipped");
                    case 142 -> {
                        click(catalogueButton("Retirer"));
                        checkCatalogueOutfit("pelagia", false);
                        catalogueButton("Équiper");
                    }
                    case 148 -> capture(api, "catalogue-unequipped");
                }
                if (detailAge > 148 && completedCaptures.get() == 21) {
                    verifyCaptures(api);
                    restore(api);
                    System.out.println("COSMETICS_NATIVE_SMOKE_PASSED " + api.minecraftVersion()
                        + " wardrobe, three wing signatures, accessory outfits, catalogue search, try-on, equip and remove");
                    done = true;
                    mc.stop();
                }
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.out.println("COSMETICS_NATIVE_SMOKE_FAILED");
                restore(api);
                done = true;
                mc.stop();
            }
        });
    }

    private CosmeticsSmoke() {}
}
