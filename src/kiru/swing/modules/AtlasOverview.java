package kiru.swing.modules;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** A 512-block region has one 256px thumbnail texture. */
final class AtlasOverview {
    private static final class Region {
        final Map<Integer,int[]> tiles=new HashMap<>();
        boolean dirty=true;
    }
    private record Sheet(Identifier id,DynamicTexture texture){}
    private final Map<AtlasArchive.Key,Region> regions=new HashMap<>();
    private final LinkedHashMap<AtlasArchive.Key,Sheet> active=new LinkedHashMap<>(128,.75f,true);
    private int count;
    record Area(int left,int top,int right,int bottom){
        Area include(int x,int z){
            return new Area(Math.min(left,x),Math.min(top,z),Math.max(right,x+16),Math.max(bottom,z+16));
        }
        int span(int width,int height){
            double side=Math.max(width,height);
            return Math.clamp((int)Math.ceil(1.12*side*Math.max((right-left)/(double)width,(bottom-top)/(double)height)),32,4096);
        }
    }
    private final Area[] bounds=new Area[2];
    Area area(boolean surface){return bounds[surface?1:0];}
    int count(){return count;}
    void clear(Minecraft mc){release(mc);regions.clear();Arrays.fill(bounds,null);count=0;}
    void release(Minecraft mc){
        for(var sheet:active.values())mc.getTextureManager().release(sheet.id());
        active.clear();
    }
    void drain(AtlasArchive store){
        for(int processed=0;processed<256;processed++){
            var entry=store.previews.poll();
            if(entry==null)return;
            var k=entry.key();
            var region=regions.computeIfAbsent(new AtlasArchive.Key(k.x()>>5,k.z()>>5,k.surface()),key->new Region());
            if(region.tiles.put((k.x()&31)+(k.z()&31)*32,entry.pixels())==null){
                count++;
                int i=k.surface()?1:0,x=k.x()*16,z=k.z()*16;
                bounds[i]=bounds[i]==null?new Area(x,z,x+16,z+16):bounds[i].include(x,z);
            }
            region.dirty=true;
        }
    }
    void prepare(Minecraft mc,int x,int z,int span,boolean surface){
        int budget=3;
        for(int a=(x-span/2-1)>>9;a<=((x+span/2+1)>>9);a++)
            for(int b=(z-span/2-1)>>9;b<=((z+span/2+1)>>9);b++){
                var key=new AtlasArchive.Key(a,b,surface);
                var region=regions.get(key);
                if(region==null)continue;
                var sheet=active.get(key);
                if(sheet!=null&&!region.dirty)continue;
                if(budget--<=0)return;
                if(sheet==null){
                    if(active.size()>=112){
                        var old=active.pollFirstEntry().getValue();
                        mc.getTextureManager().release(old.id());
                    }
                    var id=Identifier.parse("kiru:atlas/region_"+a+"_"+b+"_"+surface);
                    var texture=new DynamicTexture(()->"Vector overview",256,256,true);
                    mc.getTextureManager().register(id,texture);
                    sheet=new Sheet(id,texture);
                    active.put(key,sheet);
                }
                var image=sheet.texture().getPixels();
                for(var tile:region.tiles.entrySet()){
                    int left=tile.getKey()%32*8,top=tile.getKey()/32*8;
                    int[] colors=tile.getValue();
                    for(int i=0;i<64;i++)image.setPixel(left+i%8,top+i/8,colors[i]);
                }
                sheet.texture().upload();
                region.dirty=false;
            }
    }
    void draw(GuiGraphicsExtractor g,MapView v,boolean surface){
        for(int a=v.chunkX(v.x())>>5;a<=(v.chunkX(v.x()+v.width())>>5);a++)
            for(int b=v.chunkZ(v.y())>>5;b<=(v.chunkZ(v.y()+v.height())>>5);b++){
                var sheet=active.get(new AtlasArchive.Key(a,b,surface));
                if(sheet==null)continue;
                int x=v.sx(a*512),z=v.sz(b*512);
                g.blit(RenderPipelines.GUI_TEXTURED,sheet.id(),x,z,0f,0f,v.sx(a*512+512)-x,v.sz(b*512+512)-z,256,256,256,256);
            }
    }
}
