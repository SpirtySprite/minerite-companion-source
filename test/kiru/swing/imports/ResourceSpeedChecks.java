package kiru.swing.imports;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import kiru.swing.appearance.TransparentPixels;
import kiru.swing.appearance.OreAppearancePack;
import kiru.swing.appearance.PackDirectoryIndex;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public final class ResourceSpeedChecks {
    public static void main(String[] args) throws Exception {
        directories();
        modelReferences();
        var random = new Random(85);
        for (int[] shape : new int[][] {{1,1},{1,24},{19,1},{2,2},{7,11},{32,32},{128,128},{127,513},{512,256}}) {
            for (int density : new int[] {0, 1, 7, 50, 93, 100}) {
                int w=shape[0], h=shape[1];
                try (var vanilla = new NativeImage(w,h,false); var fast = new NativeImage(w,h,false)) {
                    for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
                        int color=random.nextInt();
                        if (random.nextInt(100)>=density) color &= 0xffffff;
                        vanilla.setPixel(x,y,color);
                        fast.setPixel(x,y,color);
                    }
                    TextureUtil.solidify(vanilla);
                    TransparentPixels.fill(fast);
                    if (!vanilla.getPixelBytes().equals(fast.getPixelBytes()))
                        throw new AssertionError("Solidify mismatch " + w + "x" + h + " density " + density);
                }
            }
        }
        for (int[] span : new int[][] {{0,1},{2,3},{9,57},{120,128},{127,128}}) {
            try(var vanilla=new NativeImage(131,128,false);var fast=new NativeImage(131,128,false)){
                for(int y=0;y<128;y++) for(int x=0;x<131;x++){
                    int color=random.nextInt()&0xffffff;
                    if(y>=span[0]&&y<span[1]&&x%3==1)color|=0x9f000000;
                    vanilla.setPixel(x,y,color);
                    fast.setPixel(x,y,color);
                }
                TextureUtil.solidify(vanilla);
                TransparentPixels.fill(fast);
                if(!vanilla.getPixelBytes().equals(fast.getPixelBytes()))
                    throw new AssertionError("Blank texture rows changed "+Arrays.toString(span));
            }
        }
        var png=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8,8,BufferedImage.TYPE_INT_ARGB),"png",png);
        byte[] bytes=png.toByteArray();
        if (!PickaxeImportReader.validPng(bytes)) throw new AssertionError("Valid PNG rejected");
        for (int i=0;i<bytes.length;i++) {
            if (PickaxeImportReader.validPng(Arrays.copyOf(bytes,i))) throw new AssertionError("Truncated PNG accepted");
            bytes[i]^=1;
            if (PickaxeImportReader.validPng(bytes)) throw new AssertionError("Corrupt chunk accepted at "+i);
            bytes[i]^=1;
        }
        System.out.println("RESOURCE_SPEED_CHECKS_PASSED ZIP overlays, generated streams, import dependencies, 59 pixel comparisons and PNG integrity");
    }

    private static void modelReferences() throws Exception {
        var source = """
            {"parent":"test:old","elements":[{"faces":{"north":{"texture":"#missing"}}}],
             "display":{"parent":"ignore"},"textures":{"layer0":"#alias","all":"demo:block/ore"},
             "parent":"test:new","overrides":[{"predicate":{"a":1},"model":"test:stage"}]}
            """;
        var original = com.google.gson.JsonParser.parseString(source).getAsJsonObject();
        original.remove("elements");
        original.remove("display");
        var header = PickaxeImportReader.references(source.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!header.equals(original)) throw new AssertionError("Model graph changed");
        for (String invalid : List.of("[]", "{}{}", "{\"elements\":[{}", "{\"textures\":", "{\"other\":{\"test\":1]}", "null")) {
            try {
                PickaxeImportReader.references(invalid.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                throw new AssertionError("Accepted malformed model " + invalid);
            } catch (java.io.IOException | RuntimeException expected) { }
        }
        var old = java.util.regex.Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
        var random = new Random(204);
        String alphabet = "abcdert43.//_:::-?\\É";
        for (int i=0;i<20000;i++) {
            var value = new StringBuilder();
            int length = random.nextInt(20);
            for (int j=0;j<length;j++) value.append(alphabet.charAt(random.nextInt(alphabet.length())));
            String id = value.toString();
            boolean accepted = old.matcher(id).matches() && !id.contains("..") && !id.contains("//");
            if (accepted != PickaxeImportReader.validIdentifier(id)) throw new AssertionError("Identifier " + id);
        }
        PathCheck.verify();
    }

    private static final class PathCheck {
        static void verify() throws Exception {
            var temp = Files.createTempDirectory("vector-ordered-imports");
            try {
                for (String slug : List.of("zeta","missing","cycle","alpha","broken")) {
                    var folder = temp.resolve(slug);
                    var files = folder.resolve("assets/kiru_library/models/imports/" + slug);
                    Files.createDirectories(files);
                    String model = "kiru_library:imports/" + slug + "/tool";
                    Files.writeString(folder.resolve("pickaxe.json"), "{\"name\":\""+slug+"\",\"model\":\""+model+"\"}");
                    String data = switch (slug) {
                        case "missing" -> "{\"textures\":{\"layer0\":\"kiru_library:imports/missing/lost\"}}";
                        case "cycle" -> "{\"parent\":\""+model+"\"}";
                        case "broken" -> "{\"elements\":[";
                        default -> "{\"elements\":[]}";
                    };
                    Files.writeString(files.resolve("tool.json"), data);
                }
                for (int i=0;i<3;i++) {
                    var result = PickaxeImportReader.read(temp);
                    if (!result.catalog().entries().stream().map(PickaxeImportReader.Entry::name).toList().equals(List.of("alpha","zeta"))
                            || !result.catalog().errors().stream().map(msg -> msg.substring(0,msg.indexOf(':'))).toList()
                                .equals(List.of("broken","cycle","missing"))
                            || result.resources().size()!=5) throw new AssertionError("Unstable import ordering " + result.catalog());
                }
            } finally {
                try (var files=Files.walk(temp)) {
                    for (var file : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(file);
                }
            }
        }
    }

    private static void directories() throws Exception {
        var path = Files.createTempFile("vector-resource-order", ".zip");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(path))) {
                for (String root : List.of("assets/", "day/assets/", "day/night/assets/", "data/")) {
                    for (String ns : List.of("demo", "demonstration", "Bad!", "")) {
                        for (String leaf : List.of("textures/", "textures/block/1.png", "textures_more/block.png",
                                "textures/2.png", "textures/block/2.png.mcmeta", "textures/block/3.png", "textures//x",
                                "items/4.json", "/test", "textures", "folder/other")) {
                            zip.putNextEntry(new ZipEntry(root + ns + "/" + leaf));
                            if (!leaf.endsWith("/")) zip.write(leaf.length());
                            zip.closeEntry();
                        }
                    }
                }
            }
            try (var file = new ZipFile(path.toFile()); var reopen = new ZipFile(path.toFile())) {
                if (!PackDirectoryIndex.eligible(file)) throw new AssertionError("Skipped nontrivial pack");
                var all = Collections.list(file.entries());
                for (String root : List.of("assets/", "day/assets/", "day/night/assets/")) {
                    var index = new PackDirectoryIndex(file, root, file.entries());
                    if (!index.owns(file) || index.owns(reopen)) throw new AssertionError("Reused across ZIP opens");
                    if (!Collections.list(index.namespaces()).stream().map(ZipEntry::getName).toList().equals(
                            all.stream().map(ZipEntry::getName).filter(name -> name.startsWith(root)).toList()))
                        throw new AssertionError("Namespace ordering changed");
                    for (String ns : List.of("demo", "demonstration", "Bad!", "", "demo/textures", "absent")) {
                        for (String folder : List.of("textures", "textures/", "textures/block", "items", "block", "", "tx")) {
                            String prefix = root + ns + "/" + folder + "/";
                            var expected = all.stream().filter(e -> !e.isDirectory()).map(ZipEntry::getName)
                                .filter(name -> name.startsWith(prefix)).toList();
                            var actual = Collections.list(index.entries(ns, folder)).stream().filter(e -> !e.isDirectory())
                                .filter(e -> e.getName().startsWith(prefix)).toList();
                            if (!expected.equals(actual.stream().map(ZipEntry::getName).toList())) throw new AssertionError(prefix);
                            for (var entry : actual) try (var data = file.getInputStream(entry)) {
                                if (data.read() < 0) throw new AssertionError("Lost resource data");
                            }
                        }
                    }
                }
            }
        } finally { Files.deleteIfExists(path); }
        byte[] content = {7, 3};
        var pack = new OreAppearancePack("test", "Vector", Map.of(
            "minerite:textures/block/ore.png", content, "minerite:textures/items/extra.png", content,
            "minecraft:textures/block/ore.png", content, "minerite:items/extra.json", content));
        var client = PackType.CLIENT_RESOURCES;
        var id = Identifier.parse("minerite:textures/block/ore.png");
        var seen = new java.util.ArrayList<Identifier>();
        pack.listResources(client, "minerite", "textures/block", (key, stream) -> seen.add(key));
        pack.listResources(PackType.SERVER_DATA, "minerite", "textures", (key, stream) -> seen.add(key));
        if (!seen.equals(List.of(id)) || pack.getNamespaces(client).size() != 2 || pack.getResource(PackType.SERVER_DATA, id) != null)
            throw new AssertionError("Generated pack namespace/path overlap");
        try (var a = pack.getResource(client,id).get(); var b = pack.getResource(client,id).get()) {
            if (a.read() != 7 || b.read() != 7 || a.read() != 3) throw new AssertionError("Shared stream position");
        }
    }
}
