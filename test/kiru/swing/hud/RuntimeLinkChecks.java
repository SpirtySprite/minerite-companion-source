package kiru.swing.hud;


public final class RuntimeLinkChecks {
    public static void main(String[] args)throws Exception{
        var updateMetadata=com.google.gson.JsonParser.parseString("{\"depends\":{\"java\":\">=25\",\"fabricloader\":\">=0.19.0\",\"minecraft\":\"26.2\"}}").getAsJsonObject();
        updateMetadata.getAsJsonObject("depends").addProperty("minecraft",kiru.swing.MinecraftTarget.VERSION);
        var available=java.util.Map.of("java","25","fabricloader","0.19.5","minecraft",kiru.swing.MinecraftTarget.VERSION);
        if(!kiru.swing.update.UpdateCompatibility.matches(updateMetadata,available::get))throw new AssertionError("Compatible update rejected");
        updateMetadata.getAsJsonObject("depends").addProperty("java",">=26");
        if(kiru.swing.update.UpdateCompatibility.matches(updateMetadata,available::get))throw new AssertionError("Incompatible Java update accepted");
        updateMetadata.getAsJsonObject("depends").addProperty("java",">=25");updateMetadata.getAsJsonObject("depends").addProperty("fabricloader",">=0.20.0");
        if(kiru.swing.update.UpdateCompatibility.matches(updateMetadata,available::get))throw new AssertionError("Incompatible loader update accepted");
        System.out.println("UPDATE_COMPATIBILITY_CHECKS_PASSED actual Fabric version predicates, Java and loader compatibility");

        var empty=net.minecraft.world.item.ItemStack.EMPTY;
        if(!kiru.swing.ui.TooltipPainter.itemLabel(empty).isEmpty()||!kiru.swing.ui.TooltipPainter.itemLabel(null).isEmpty())throw new AssertionError("Empty tooltips attempted an item-name lookup");
        if(kiru.swing.ui.TooltipPainter.contentItem(empty,false)!=empty||kiru.swing.ui.TooltipPainter.contentItem(null,false)!=empty)throw new AssertionError("Title-screen tooltip retained item content");
        System.out.println("TITLE_TOOLTIP_CHECKS_PASSED empty item identity before item components are bound");
        var id=java.util.UUID.fromString("12345678-1234-1234-1234-123456789abc");
        var profile=new com.mojang.authlib.GameProfile(id,"CompanionTest");
        if(!profile.id().equals(id)||!profile.name().equals("CompanionTest"))throw new AssertionError("Minecraft profile API mismatch");
        var nativeFont=net.minecraft.network.chat.Component.literal("Évolution").getStyle().getFont();
        for(boolean heading:new boolean[]{false,true}){
            kiru.swing.ui.UiOptions.current.smoothText=true;
            if(kiru.swing.front.FrontTheme.type("\u00c9volution",heading).getStyle().getFont().equals(nativeFont))throw new AssertionError("Smooth menu font missing");
            if(!kiru.swing.front.FrontTheme.type("Titre \ua595",heading).getStyle().getFont().equals(nativeFont))throw new AssertionError("Server glyph font replaced");
            kiru.swing.ui.UiOptions.current.smoothText=false;
            if(!kiru.swing.front.FrontTheme.type("\u00c9volution",heading).getStyle().getFont().equals(nativeFont))throw new AssertionError("Native font preference ignored");
        }
        kiru.swing.ui.UiOptions.current.smoothText=true;
        var uiStyle=kiru.swing.front.FrontTheme.type("Précédent",false).getStyle();
        if(!kiru.swing.ui.UiFontSampling.smooth(uiStyle))throw new AssertionError("UI outline glyphs still use nearest-neighbour filtering");
        if(kiru.swing.ui.UiFontSampling.smooth(net.minecraft.network.chat.Style.EMPTY))throw new AssertionError("Vanilla glyph filtering changed");
        if(kiru.swing.ui.UiFontSampling.smooth(kiru.swing.front.FrontTheme.type("Titre \ua595",false).getStyle()))throw new AssertionError("Server bitmap glyph filtering changed");
        kiru.swing.ui.UiOptions.current.smoothText=false;
        if(kiru.swing.ui.UiFontSampling.smooth(uiStyle))throw new AssertionError("Native-text preference still filters outline glyphs");
        kiru.swing.ui.UiOptions.current.smoothText=true;
        if(!kiru.swing.front.FrontTheme.type("KiruGoldzZz",false).getString().equals("KiruGoldzZz"))throw new AssertionError("Username changed by UI typography");
        var mask=javax.imageio.ImageIO.read(java.nio.file.Path.of("assets/kiru/textures/ui/rounded.png").toFile());
        if(mask.getWidth()!=256||mask.getHeight()!=256)throw new AssertionError("Rounded corners lost their high-resolution mask");
        if((mask.getRGB(0,0)>>>24)!=0||(mask.getRGB(128,0)>>>24)!=255)throw new AssertionError("Rounded mask has invalid outer or straight edges");
        int partial=0;for(int y=0;y<64;y++)for(int x=0;x<64;x++){int alpha=mask.getRGB(x,y)>>>24;if(alpha>0&&alpha<255)partial++;}
        if(partial<100)throw new AssertionError("Rounded mask lost its anti-aliased edge");
        var serverIcons=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("assets/kiru/server-icons.json"))).getAsJsonObject();
        for(String icon:java.util.List.of("balance","gems","prestige","mining_distance","speed","mining_speed")){
            var path=java.nio.file.Path.of("assets/kiru/textures/server/"+icon+".png");var data=java.nio.file.Files.readAllBytes(path);
            String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(data));
            if(!hash.equals(serverIcons.getAsJsonObject(icon).get("sha256").getAsString()))throw new AssertionError("Original server icon changed: "+icon);
            var sprite=javax.imageio.ImageIO.read(path.toFile());if(sprite.getWidth()!=16||sprite.getHeight()!=16)throw new AssertionError("Server icon dimensions changed");
            int visible=0,clear=0;for(int y=0;y<16;y++)for(int x=0;x<16;x++){if((sprite.getRGB(x,y)>>>24)>0)visible++;else clear++;}
            if(visible==0||clear==0)throw new AssertionError("Invisible or opaque server sprite: "+icon);
        }
        net.minecraft.client.gui.screens.FaviconTexture.class.getMethod("upload",com.mojang.blaze3d.platform.NativeImage.class);
        net.minecraft.client.gui.Gui.class.getMethod("setScreen",net.minecraft.client.gui.screens.Screen.class);
        net.minecraft.client.gui.Gui.class.getMethod("extractRenderState",net.minecraft.client.DeltaTracker.class,boolean.class,boolean.class);
        net.minecraft.client.renderer.GameRenderer.class.getMethod("render",kiru.swing.MinecraftTarget.VERSION.equals("26.3")?new Class<?>[0]:new Class<?>[]{net.minecraft.client.DeltaTracker.class,boolean.class});
        net.minecraft.client.gui.screens.Screen.class.getMethod("extractRenderStateWithTooltipAndSubtitles",net.minecraft.client.gui.GuiGraphicsExtractor.class,int.class,int.class,float.class);
        var blit=net.minecraft.client.gui.GuiGraphicsExtractor.class.getDeclaredMethod("innerBlit",com.mojang.blaze3d.pipeline.RenderPipeline.class,com.mojang.blaze3d.textures.GpuTextureView.class,com.mojang.blaze3d.textures.GpuSampler.class,int.class,int.class,int.class,int.class,float.class,float.class,float.class,float.class,int.class);
        if(!java.lang.reflect.Modifier.isPrivate(blit.getModifiers()))throw new AssertionError("Transition texture hook changed");
        com.mojang.blaze3d.systems.CommandEncoder.class.getMethod("copyTextureToTexture",com.mojang.blaze3d.textures.GpuTexture.class,com.mojang.blaze3d.textures.GpuTexture.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class);
        var tooltipTypes=new java.util.ArrayList<Class<?>>(java.util.List.of(net.minecraft.client.gui.Font.class,java.util.List.class,int.class,int.class,net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner.class,net.minecraft.resources.Identifier.class));
        if(kiru.swing.MinecraftTarget.VERSION.equals("26.3"))tooltipTypes.add(boolean.class);
        net.minecraft.client.gui.GuiGraphicsExtractor.class.getMethod("tooltip",tooltipTypes.toArray(Class<?>[]::new));
        net.minecraft.client.gui.GuiGraphicsExtractor.class.getMethod("text",net.minecraft.client.gui.Font.class,net.minecraft.util.FormattedCharSequence.class,int.class,int.class,int.class,boolean.class);
        net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("hoveredSlot");
        var chatLoader=net.minecraft.client.gui.components.ChatComponent.class.getClassLoader();
        net.minecraft.client.gui.components.ChatComponent.class.getDeclaredMethod("forEachLine",Class.forName("net.minecraft.client.gui.components.ChatComponent$AlphaCalculator",false,chatLoader),Class.forName("net.minecraft.client.gui.components.ChatComponent$LineConsumer",false,chatLoader));
        System.out.println("RUNTIME_LINK_CHECKS_PASSED exact Minecraft "+kiru.swing.MinecraftTarget.VERSION+" APIs");
    }
}
