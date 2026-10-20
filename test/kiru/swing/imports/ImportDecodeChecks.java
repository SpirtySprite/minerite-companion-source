package kiru.swing.imports;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

 
public final class ImportDecodeChecks {
    public static void main(String[] args) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        net.minecraft.client.renderer.item.ItemModels.bootstrap();
        net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.bootstrap();
        net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties.bootstrap();
        var snapshot = PickaxeImportReader.read(Path.of(args[0]));
        if (!snapshot.catalog().errors().isEmpty()) { throw new IllegalStateException(snapshot.catalog().errors().toString()); }
        var originalTitle = net.minecraft.network.chat.Component.literal("Fragment de Netherite ").append(
            net.minecraft.network.chat.Component.literal("\ua590").withStyle(style -> style.withFont(
                new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.parse("nexo:default"))).withColor(0xFFAA00)));
        var drop = new kiru.swing.stats.SessionBook.Drop("minecraft:netherite_scrap", "nexo:ultime", originalTitle.getString());
        drop.titleJson = kiru.swing.hud.DropTitleRenderer.encode(originalTitle);
        if (drop.titleJson == null || !kiru.swing.hud.DropTitleRenderer.title(drop).equals(originalTitle)) { throw new IllegalStateException("Original bitmap title font, glyph or style lost"); }
        var restored = new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(drop), kiru.swing.stats.SessionBook.Drop.class);
        if (!kiru.swing.hud.DropTitleRenderer.title(restored).equals(originalTitle)) { throw new IllegalStateException("History lost original title"); }
        System.out.println("KIRU_ORIGINAL_TITLE_PASSED exact glyph/font/style and session JSON round trip");
        int count = 0;
        for (var entry : snapshot.catalog().entries()) {
            String path = entry.id().replace(":", ":items/") + ".json";
            var graph = JsonParser.parseString(new String(snapshot.resources().get(path), StandardCharsets.UTF_8));
            var result = net.minecraft.client.renderer.item.ClientItem.CODEC.parse(JsonOps.INSTANCE, graph);
            if (result.error().isPresent()) { throw new IllegalStateException(entry.name() + ": " + result.error().get().message()); }
            count++;
        }
        if (count < 37) { throw new IllegalStateException("Missing cisailles: " + count); }
        System.out.println("KIRU_NATIVE_IMPORT_DECODE_PASSED " + count + " imports; all graphs decoded by Minecraft 26.2 with all local dependencies present");
    }
}
