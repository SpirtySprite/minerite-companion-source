package kiru.swing.modules;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.*;
import kiru.swing.mixin.AtlasSpriteAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** 8x8 texels per block, 16x16 rolling chunk slots. Upload only changed tiles. */
final class AtlasTerrain {
    static final int TILE=128,SIZE=TILE*16;
    static final Identifier ID=Identifier.parse("kiru:terrain_atlas");
    private record Face(int[] rgb,BlockTintSource tint){}
    private record Tile(int x,int z,long hash){}
    private final Tile[] slots=new Tile[256];
    private final IdentityHashMap<BlockState,Face> palette=new IdentityHashMap<>();
    private final Face fallback=new Face(null,null);
    private final Face[] faces=new Face[256];
    private final int[] colors=new int[256],height=new int[256],shade=new int[256];
    private final ByteBuffer scratch=ByteBuffer.allocateDirect(TILE*TILE*4);
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
    private DynamicTexture texture;
    private Object models;
    private boolean surface;
    private int cx,cz,y,cursor,radius,localCursor;
    private AtlasArchive archive;
    private final Tile[] captured=new Tile[256];
    private static final int[] offsets=new int[225];
    static {
        List<Integer> list=new ArrayList<>();
        for(int i=0;i<225;i++)list.add(i);
        list.sort(Comparator.comparingInt(i->Math.max(Math.abs(i%15-7),Math.abs(i/15-7))));
        for(int i=0;i<225;i++)offsets[i]=list.get(i);
    }
    void reset(){Arrays.fill(slots,null);cursor=0;}
    void release(Minecraft mc){
        reset();palette.clear();models=null;archive=null;Arrays.fill(captured,null);
        if(texture!=null){mc.getTextureManager().release(ID);texture=null;}
    }
    private Face read(Minecraft mc,BlockState state){
        var set=mc.getModelManager().getBlockStateModelSet();
        var model=set.get(state);
        if(model==set.missingModel())return fallback;
        var parts=new ArrayList<BlockStateModelPart>();
        model.collectParts(RandomSource.create(42),parts);
        var sprite=model.particleMaterial().sprite();
        BlockTintSource tint=null;
        outer:for(var part:parts){
            var up=part.getQuads(Direction.UP);
            for(var quad:up.isEmpty()?part.getQuads(null):up){
                if(quad.direction()!=Direction.UP)continue;
                var mat=quad.materialInfo();
                sprite=mat.sprite();
                if(mat.isTinted())tint=mc.getBlockColors().getTintSource(state,mat.tintIndex());
                break outer;
            }
        }
        var contents=sprite.contents();
        var image=((AtlasSpriteAccessor)(Object)contents).vector$atlasPixels();
        if(image==null||image.isClosed())return fallback;
        int w=contents.width(),h=contents.height();
        int[] rgb=sampleFace(image,w,h);
        if(rgb[0]!=0 && Arrays.stream(rgb).allMatch(c->c==rgb[0]) && tint==null){
            // Nightfall uses flat walls. Apply the same stone relief to all of
            // them, without looking up the identity of concealed ore blocks.
            if(grain==null)grain=loadGrain(mc);
            for(int i=0;i<64;i++)rgb[i]=relief(rgb[i],grain[i]);
        }
        return new Face(rgb,tint);
    }
    private int[] grain;
    static int relief(int color,int delta){
        int result=0xff000000;
        for(int shift=0;shift<=16;shift+=8)
            result|=Math.clamp((color>>shift&255)+delta,0,255)<<shift;
        return result;
    }
    private static int[] loadGrain(Minecraft mc){
        var file=mc.getVanillaPackResources().getResource(net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                Identifier.parse("minecraft:textures/block/stone.png"));
        if(file!=null)try(var input=file.get();var stone=com.mojang.blaze3d.platform.NativeImage.read(input)){
            int[] values=sampleFace(stone,stone.getWidth(),stone.getHeight());
            int sum=0;
            for(int c:values)sum+=c&255;
            for(int i=0;i<64;i++)values[i]=Math.clamp((values[i]&255)-sum/64,-14,14);
            return values;
        }catch(java.io.IOException ignored){}
        return new int[64];
    }
    private static int[] sampleFace(com.mojang.blaze3d.platform.NativeImage image,int w,int h){
        int[] rgb=new int[64];
        for(int j=0;j<8;j++)for(int i=0;i<8;i++){
            int red=0,green=0,blue=0,count=0;
            for(int v=0;v<2;v++)for(int u=0;u<2;u++){
                int c=image.getPixel((4*i+2*u+1)*w/32,(4*j+2*v+1)*h/32);
                if((c>>>24)<64)continue;
                red+=c>>16&255;green+=c>>8&255;blue+=c&255;count++;
            }
            if(count>0)rgb[j*8+i]=0xff000000|(red/count<<16)|(green/count<<8)|blue/count;
        }
        return rgb;
    }
    void tick(Minecraft mc,int px,int pz,int altitude,int span,boolean big,boolean outside,AtlasArchive storage){
        archive=storage;
        var set=mc.getModelManager().getBlockStateModelSet();
        if(models!=set){models=set;palette.clear();reset();}
        if(texture==null){
            texture=new DynamicTexture(()->"Vector terrain",SIZE,SIZE,false);
            mc.getTextureManager().register(ID,texture);
        }
        if(surface!=outside || !outside && Math.abs(altitude-y)>8){reset();Arrays.fill(captured,null);}
        int r=Math.min(7,(span+31)/32);
        if(cx!=(px>>4)||cz!=(pz>>4)||(!outside && altitude!=y)||radius!=r)cursor=0;
        cx=px>>4;cz=pz>>4;y=altitude;surface=outside;radius=r;
        int playerX=mc.player.getBlockX()>>4,playerZ=mc.player.getBlockZ()>>4;
        boolean away=span>224 || Math.abs(playerX-cx)>1 || Math.abs(playerZ-cz)>1;
        if(away){
            for(int i=0;i<3;i++){
                int off=offsets[localCursor++%25];
                sample(mc,playerX+off%15-7,playerZ+off/15-7,false);
            }
        }
        if(archive!=null)for(int n=0;n<8;n++){
            var restored=archive.poll();
            if(restored==null)break;
            int a=restored.key().x(),b=restored.key().z();
            if(span>224 || restored.pixels()==null || restored.key().surface()!=surface ||
                    Math.abs(a-cx)>r || Math.abs(b-cz)>r || present(a,b))continue;
            scratch.clear();scratch.put(restored.pixels());scratch.flip();
            upload(a,b,Long.MIN_VALUE);
        }
        if(span>224)return;
        int tiles=(2*r+1)*(2*r+1);
        for(int i=0;i<(big?10:3);i++){
            if(cursor>=tiles){cursor=0;if(i>0)break;}
            int off=offsets[cursor++];
            int a=cx+off%15-7,b=cz+off/15-7;
            if(mc.level.hasChunk(a,b) && (surface || Math.abs(a-playerX)<=3 && Math.abs(b-playerZ)<=3))
                sample(mc,a,b,true);
            else if(archive!=null && !present(a,b))archive.request(new AtlasArchive.Key(a,b,surface));
        }
    }
    private boolean present(int a,int b){
        var slot=slots[(a&15)+(b&15)*16];
        return slot!=null && slot.x==a && slot.z==b;
    }
    private void sample(Minecraft mc,int a,int b,boolean display){
        if(!mc.level.hasChunk(a,b))return;
        var chunk=mc.level.getChunk(a,b);
        int x=a*16,z=b*16;
        long hash=17;
        for(int n=0;n<256;n++){
            int i=n%16,k=n/16;
            int top=surface?chunk.getHeight(Heightmap.Types.WORLD_SURFACE,i,k):y+1;
            int floor=surface?top-6:y-16;
            int h=top;
            faces[n]=fallback;colors[n]=0xff172332;
            for(;h>=floor;h--){
                pos.set(x+i,h,z+k);
                var state=chunk.getBlockState(pos);
                if(state.isAir())continue;
                var map=state.getMapColor(mc.level,pos);
                if(map==MapColor.NONE)continue;
                if(map==MapColor.WATER){
                    int depth=0;
                    while(depth<5 && !chunk.getBlockState(pos.set(x+i,h-depth-1,z+k)).getFluidState().isEmpty())depth++;
                    colors[n]=0xff459bd2-depth*0x070b06;
                }else{
                    Face face=palette.get(state);
                    if(face==null){
                        try{face=read(mc,state);}catch(RuntimeException ex){face=fallback;}
                        palette.put(state,face);
                    }
                    faces[n]=face;
                    colors[n]=face.rgb==null?map.calculateARGBColor(MapColor.Brightness.HIGH):
                        face.tint==null?0xffffffff:face.tint.colorInWorld(state,mc.level,pos);
                }
                break;
            }
            height[n]=h;
            hash=hash*1000003+System.identityHashCode(faces[n]);
            hash=hash*1000003+colors[n];
            hash=hash*1000003+h;
        }
        if(!surface)hash=hash*31+y;
        int slot=(a&15)+(b&15)*16;
        var prev=display?slots[slot]:captured[slot];
        if(prev!=null && prev.x==a && prev.z==b && prev.hash==hash)return;
        for(int n=0;n<256;n++){
            int h=height[n],west=height[n%16==0?n:n-1],north=height[n<16?n:n-16];
            int east=height[n%16==15?n:n+1],south=height[n>=240?n:n+16];
            int slope=(south-north)*2+east-west;
            int light=232+Math.clamp(slope*10,-46,45)-Math.clamp((Math.max(north,west)-h)*16,0,50);
            if(!surface)light-=Math.clamp((y-h-1)*6,0,88);
            shade[n]=light;
        }
        scratch.clear();
        for(int row=0;row<TILE;row++)for(int col=0;col<TILE;col++){
            int n=(row/8)*16+col/8;
            var rgb=faces[n].rgb;
            int c=rgb==null?0xffffffff:rgb[(row%8)*8+col%8];
            if(c==0)c=0xff898e79;
            int tint=colors[n],light=shade[n];
            for(int shift=16;shift>=0;shift-=8){
                int channel=(c>>shift&255)*(tint>>shift&255)*light/65025;
                scratch.put((byte)Math.min(255,channel));
            }
            scratch.put((byte)255);
        }
        scratch.flip();
        if(archive!=null){
            byte[] copy=new byte[scratch.remaining()];
            scratch.get(0,copy);
            if(!archive.save(new AtlasArchive.Key(a,b,surface),copy))hash=Long.MIN_VALUE;
        }
        captured[slot]=new Tile(a,b,hash);
        if(display)upload(a,b,hash);
    }
    private void upload(int a,int b,long hash){
        int slot=(a&15)+(b&15)*16;
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),scratch,0,0,(a&15)*TILE,(b&15)*TILE,TILE,TILE);
        slots[slot]=new Tile(a,b,hash);
    }
    void draw(GuiGraphicsExtractor g,MapView v){
        if(texture==null)return;
        for(int a=v.chunkX(v.x());a<=v.chunkX(v.x()+v.width());a++)
            for(int b=v.chunkZ(v.y());b<=v.chunkZ(v.y()+v.height());b++){
                var tile=slots[(a&15)+(b&15)*16];
                if(tile==null||tile.x!=a||tile.z!=b)continue;
                int x=v.sx(a*16),z=v.sz(b*16);
                g.blit(RenderPipelines.GUI_TEXTURED,ID,x,z,(a&15)*TILE,(b&15)*TILE,v.sx(a*16+16)-x,v.sz(b*16+16)-z,TILE,TILE,SIZE,SIZE);
            }
    }
}
