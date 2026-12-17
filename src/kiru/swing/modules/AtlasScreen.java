package kiru.swing.modules;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class AtlasScreen extends Screen {
    private double cx,cz,downX,downY;
    private boolean dragging,moved;
    int span=80;
    AtlasScreen(){
        super(Component.literal("Atlas"));
        center();
    }
    private void center(){
        var p=net.minecraft.client.Minecraft.getInstance().player;
        cx=p.getX();cz=p.getZ();
    }
    private void fit(){
        var area=ChunkAtlas.explored();
        if(area==null){center();span=80;return;}
        cx=(area.left()+area.right())*.5;
        cz=(area.top()+area.bottom())*.5;
        span=area.span(view().width(),view().height());
    }
    int centerX(){return (int)Math.floor(cx);}
    int centerZ(){return (int)Math.floor(cz);}
    private MapView view(){return new MapView(0,32,width,Math.max(1,height-57),cx,cz,span);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(KeyEvent event){
        if(ChunkAtlas.open.matches(event)){onClose();return true;}
        if(event.key()==70){fit();return true;}
        if(event.key()==32){center();span=80;return true;}
        if(event.key()==61 || event.key()==45){zoom(event.key()==61?1:-1,width*.5,height*.5);return true;}
        return super.keyPressed(event);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.button()==0)for(var button:tools())if(button.over(e.x(),e.y())){
            runTool(button.id);return true;
        }
        if(!view().inside(e.x(),e.y()))return super.mouseClicked(e,twice);
        if(e.button()==1){
            var v=view();
            ChunkAtlas.pin=net.minecraft.core.BlockPos.containing(v.wx(e.x()),minecraft.player.getY(),v.wz(e.y()));
            return true;
        }
        if(e.button()!=0)return false;
        downX=e.x();downY=e.y();moved=false;dragging=true;return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(!dragging)return false;
        if(!moved && Math.hypot(e.x()-downX,e.y()-downY)<3)return true;
        moved=true;
        cx=Math.clamp(cx-dx/view().scale(),-29999984,29999984);
        cz=Math.clamp(cz-dy/view().scale(),-29999984,29999984);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(e.button()!=0 || !dragging)return super.mouseReleased(e);
        dragging=false;
        if(!moved && view().inside(e.x(),e.y())){
            var v=view();
            cx=v.chunkX(e.x())*16+8;
            cz=v.chunkZ(e.y())*16+8;
            span=Math.clamp((int)Math.ceil(19.0*width/v.height()),32,4096);
        }
        return true;
    }
    private void zoom(int dir,double mx,double my){
        var old=view();
        span=Math.clamp((int)Math.round(span*(dir>0?.8:1.25)),16,4096);
        var next=view();
        cx+=old.wx(mx)-next.wx(mx);
        cz+=old.wz(my)-next.wz(my);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(dy!=0)zoom(dy>0?1:-1,mx,my);
        return true;
    }
    private static final int MINT=0xff70f4ce, WHITE=0xfff3f6fa, DIM=0xffadbed1, GOLD=0xffffc168;
    private enum Tool { LAYER, GRID, RADAR, FIT, CLOSE, IN, OUT, CENTER, PIN, CLEAR }
    private record Button(Tool id,int x,int y,int w,String text,boolean active,String help){
        boolean over(double mx,double my){return mx>=x && mx<x+w && my>=y && my<y+20;}
    }
    private java.util.List<Button> tools(){
        var buttons=new java.util.ArrayList<Button>();
        var cfg=ModuleSettings.data;
        int offset=width<420?7:100;
        buttons.add(new Button(Tool.LAYER,offset,6,64,cfg.atlasSurface?"Surface":"Altitude",true,"Basculer entre le relief extérieur et votre altitude"));
        buttons.add(new Button(Tool.GRID,offset+67,6,46,"Grille",cfg.atlasGrid,"Afficher les limites des chunks"));
        buttons.add(new Button(Tool.RADAR,offset+116,6,50,"Radar",ChunkAtlas.labels,"Afficher les relevés des chunks"));
        buttons.add(new Button(Tool.FIT,offset+169,6,54,"Explorer",false,"Cadrer les zones enregistrées  [F]"));
        buttons.add(new Button(Tool.CLOSE,width-27,6,20,"×",false,"Fermer la carte"));
        int y=height/2-34;
        buttons.add(new Button(Tool.IN,width-29,y,21,"+",false,"Zoom avant"));
        buttons.add(new Button(Tool.OUT,width-29,y+21,21,"−",false,"Zoom arrière"));
        buttons.add(new Button(Tool.CENTER,width-29,y+47,21,"",false,"Recentrer sur le joueur  [Espace]"));
        if(ChunkAtlas.pin!=null){
            var p=ChunkAtlas.pin;
            double distance=Math.hypot(p.getX()+.5-minecraft.player.getX(),p.getZ()+.5-minecraft.player.getZ());
            buttons.add(new Button(Tool.PIN,8,39,106,"Repère  "+Math.round(distance)+" m",true,"Aller au repère sur la carte"));
            buttons.add(new Button(Tool.CLEAR,115,39,20,"×",false,"Retirer le repère"));
        }
        return buttons;
    }
    private void runTool(Tool id){
        var cfg=ModuleSettings.data;
        switch(id){
            case LAYER->{cfg.atlasSurface=!cfg.atlasSurface;ModuleSettings.save();}
            case GRID->{cfg.atlasGrid=!cfg.atlasGrid;ModuleSettings.save();}
            case RADAR->ChunkAtlas.labels=!ChunkAtlas.labels;
            case FIT->fit();
            case CLOSE->onClose();
            case CENTER->center();
            case IN,OUT->zoom(id==Tool.IN?1:-1,width*.5,height*.5);
            case CLEAR->ChunkAtlas.pin=null;
            case PIN->{cx=ChunkAtlas.pin.getX()+.5;cz=ChunkAtlas.pin.getZ()+.5;}
        }
    }
    private void drawTool(GuiGraphicsExtractor g,Button tool,boolean over){
        int x=tool.x,y=tool.y,w=tool.w;
        boolean pin=tool.id==Tool.PIN;
        int accent=pin?GOLD:MINT;
        g.fill(x,y,x+w,y+20,over?0xff304252:tool.active?(pin?0xf6382d21:0xf21a3a38):0xf0131c28);
        g.outline(x,y,w,20,over?WHITE:tool.active?accent:0xff354556);
        if(tool.id==Tool.CENTER){
            int a=x+10,b=y+10;
            g.outline(a-4,b-4,9,9,MINT);
            g.fill(a,b-6,a+1,b+7,WHITE);g.fill(a-6,b,a+7,b+1,WHITE);
        }else g.centeredText(font,tool.text,x+w/2,y+6,tool.active?accent:WHITE);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var p=minecraft.player;
        if(p==null)return;
        var v=view();
        g.fill(0,0,width,height,0xff0a1018);
        ChunkAtlas.draw(g,v,true);
        int a=v.chunkX(mx),b=v.chunkZ(my);
        var buttons=tools();
        Button hovered=null;
        for(var button:buttons)if(button.over(mx,my))hovered=button;
        if(v.inside(mx,my) && hovered==null && !dragging){
            int l=v.sx(a*16),top=v.sz(b*16);
            g.enableScissor(0,v.y(),width,v.y()+v.height());
            g.outline(l,top,v.sx(a*16+16)-l,v.sz(b*16+16)-top,0xe6ffffff);
            g.disableScissor();
        }
        if(width>=420){
            kiru.swing.ui.ModuleIdentity.draw(g,"atlas",9,7,18);
            g.text(font,"ATLAS",34,12,WHITE,true);
            g.fill(86,8,87,24,0xff374555);
        }
        g.fill(0,31,width,32,0xff344552);
        g.fill(0,height-25,width,height-24,0xff344552);
        String y="Y "+p.getBlockY();
        g.text(font,y,width-40-font.width(y),12,MINT,true);
        for(var button:buttons)drawTool(g,button,hovered==button);
        int units=1;
        while(units*v.scale()<36)units*=2;
        int len=(int)Math.round(v.scale()*units);
        int h=height-39;
        g.fill(8,h-9,24+len+font.width(units+" m"),h+8,0xd8091018);
        g.fill(13,h+1,13+len,h+2,WHITE);
        g.fill(13,h-3,14,h+2,WHITE);
        g.fill(12+len,h-3,13+len,h+2,WHITE);
        g.text(font,units+" m",18+len,h-5,WHITE,true);
        if(ChunkAtlas.storageFailed()){g.text(font,"Sauvegarde de la carte indisponible",9,height-16,0xffff9084,true);}
        else if(hovered!=null){
            g.text(font,hovered.help,9,height-16,MINT,true);
        }else{
            int wx=(int)Math.floor(v.wx(mx)),wz=(int)Math.floor(v.wz(my));
            String where="X "+wx+"   Z "+wz;
            g.text(font,where,9,height-16,WHITE,true);
            var scan=ChunkAtlas.radar.get(a,b);
            String chunk="Chunk "+a+", "+b+(scan==null?"":"   ·   "+scan.total()+" blocs");
            int start=25+font.width(where);
            g.text(font,chunk,start,height-16,scan==null?DIM:GOLD,true);
            String tip=ChunkAtlas.savedCount()+" tuiles   ·   Remise à zéro 6 h (Paris)";
            if(start+font.width(chunk)+font.width(tip)+22<width)
                g.text(font,tip,width-10-font.width(tip),height-16,DIM,true);
        }
    }
}
