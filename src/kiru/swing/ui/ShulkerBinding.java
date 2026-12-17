package kiru.swing.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import kiru.swing.compat.NativeInput;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;

/** Screens do not forward held keys to KeyMapping.isDown(). Poll only while a preview can open. */
public final class ShulkerBinding {
    public static final String NAME = "key.vector.shulker_preview";
    private static KeyMapping binding;
    private static boolean scanHeld;

    public static void initialize(KeyMapping.Category category) {
        binding = KeyMappingHelper.registerKeyMapping(new KeyMapping(NAME, InputConstants.KEY_LCONTROL, category));
    }

    public static String label() {
        if (binding == null || binding.isDefault()) return "Ctrl";
        return binding.isUnbound() ? "Sans touche" : binding.getTranslatedKeyMessage().getString();
    }

    static boolean press(KeyEvent event) {
        if (binding == null || binding.isUnbound()) return false;
        if (binding.isDefault()) return HoldPreviewSession.trigger(event.key());
        if (!binding.matches(event)) return false;
        scanHeld = NativeInput.isScanCode(KeyMappingHelper.getBoundKeyOf(binding));
        return true;
    }

    static void release(KeyEvent event) {
        if (scanHeld && binding != null && binding.matches(event)) scanHeld = false;
    }

    static void reset() { scanHeld = false; }

    static boolean mouse(int button) {
        if (binding == null || binding.isUnbound()) return false;
        var key = KeyMappingHelper.getBoundKeyOf(binding);
        return key.getType() == InputConstants.Type.MOUSE && key.getValue() == button;
    }

    static boolean held(Window window) {
        if (binding == null || binding.isUnbound()) return false;
        var key = KeyMappingHelper.getBoundKeyOf(binding);
        if (key.getType() == InputConstants.Type.MOUSE) return NativeInput.mouseButton(window.handle(), key.getValue()) == 1;
        if (NativeInput.isScanCode(key)) return scanHeld;
        return NativeInput.keyDown(window, key.getValue())
            || binding.isDefault() && NativeInput.keyDown(window, InputConstants.KEY_RCONTROL);
    }

    private ShulkerBinding() {}
}
