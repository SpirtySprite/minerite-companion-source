package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.List;
import kiru.swing.compat.NativeInput;

/** Resolve the real platform's mapping names without polling hardware or opening a window. */
public final class ShortcutChecks {
    public static void main(String[] args) throws ReflectiveOperationException {
        verifyMigration();
        var known = new HashSet<String>();
        for (var layout : List.of(ShortcutLayout.ROWS, ShortcutLayout.PAD)) {
            check(layout.size() == 6, "keyboard height");
            for (var row : layout) for (var id : row.split(" ")) {
                if (id.equals("_")) continue;
                var name = "key.keyboard." + id;
                check(known.add(name), "duplicate "+name);
                var key = InputConstants.getKey(name);
                check(name.equals(key.getName()) && !key.equals(InputConstants.UNKNOWN), name);
                check(ShortcutLayout.pad(name) == (layout == ShortcutLayout.PAD), "page "+name);
                check(!ShortcutLayout.label(name, "A").isEmpty(), "empty "+name);
            }
        }
        var buttons = new int[] {InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOUSE_BUTTON_RIGHT,
            InputConstants.MOUSE_BUTTON_MIDDLE, InputConstants.MOUSE_BUTTON_4, InputConstants.MOUSE_BUTTON_5};
        for (int i=0; i<buttons.length; i++) {
            String code = "key.mouse." + ShortcutLayout.MOUSE.get(i);
            var key = InputConstants.getKey(code);
            check(key.getType()==InputConstants.Type.MOUSE && key.getValue()==buttons[i], code+" platform index");
            check(ShortcutLayout.label(code,"").equals("Souris "+(i+1)), code+" label");
        }
        check(known.contains("key.keyboard."+NativeInput.NUMPAD_DECIMAL), "numpad decimal");
        check(ShortcutLayout.cap("key.keyboard.q","a").equals("A"), "use local key names");
        check(ShortcutLayout.cap("key.keyboard.1","&").equals("&"), "localized numbers");
        check(ShortcutLayout.bindable("key.keyboard.left.alt"), "perspective");
        for (String id : List.of("escape","backspace","delete","unknown"))
            check(!ShortcutLayout.bindable("key.keyboard."+id), "reserved "+id);
        check(ShortcutLayout.describe(Perspective.NAME, "").group().equals("Caméra"), "perspective group");
        check(ShortcutLayout.describe(kiru.swing.ui.ShulkerBinding.NAME, "").group().equals("Inventaire"), "preview group");
        check(ShortcutLayout.describe("key.vector.extension","Third party").label().equals("Third party"), "extension label");
        System.out.println("SHORTCUT_CHECKS_PASSED "+known.size()+" keyboard positions, 5 mouse buttons and localized labels");
    }

    private static void verifyMigration() throws ReflectiveOperationException {
        var options = new net.minecraft.nbt.CompoundTag();
        options.putString("key_key.kiru.shulker_preview", "key.keyboard.left.alt");
        options.putString("key_key.kiru.zoom", "key.keyboard.z");
        options.putString("key_key.vector.zoom", "key.keyboard.unknown");
        options.putString("key_key.jump", "key.keyboard.space");
        var callback = new org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<>("dataFix", false, options);
        var mixin = new kiru.swing.mixin.VectorKeyMigrationMixin() {};
        var migrate = kiru.swing.mixin.VectorKeyMigrationMixin.class.getDeclaredMethod(
            "vector$importBindings", options.getClass(), callback.getClass());
        migrate.setAccessible(true);
        migrate.invoke(mixin, options, callback);
        migrate.invoke(mixin, options, callback);
        check(options.getString("key_key.vector.shulker_preview").orElseThrow().equals("key.keyboard.left.alt"), "legacy shortcut");
        check(options.getString("key_key.vector.zoom").orElseThrow().equals("key.keyboard.unknown"), "keep unbound shortcut");
        check(options.size() == 5 && options.getString("key_key.jump").orElseThrow().equals("key.keyboard.space"), "unrelated keys");
    }

    private static void check(boolean ok,String message) {
        if(!ok) throw new AssertionError(message);
    }
}
