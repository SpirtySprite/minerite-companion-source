package kiru.swing.front;

import java.util.*;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.client.renderer.RenderPipelines;


public final class CompanionServersScreen extends JoinMultiplayerScreen {
    public static boolean vanillaNext;
    private static final net.minecraft.resources.Identifier SERVER_MARK = net.minecraft.resources.Identifier.parse("kiru:textures/ui/minerite.png");
    private static final java.util.concurrent.ExecutorService PINGS=java.util.concurrent.Executors.newFixedThreadPool(4,Thread.ofPlatform().daemon().name("minerite-server-ping-",0).factory());
    private record Hit(int x,int y,int w,int h,ServerData server){boolean contains(double mx,double my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}}
    private static final class Icon implements AutoCloseable {
        FaviconTexture texture;int fingerprint=Integer.MIN_VALUE;boolean ready;
        public void close(){if(texture!=null&&!texture.isClosed())texture.close();}
    }
    private final Screen parent;
    private final Map<String,AbstractButton> nativeButtons=new LinkedHashMap<>();
    private final List<Hit> rows=new ArrayList<>();
    private final Map<String,Icon> icons=new HashMap<>();
    private final Set<ServerData> pinged=Collections.newSetFromMap(new IdentityHashMap<>());
    private EditBox search;
    private Button filterButton;
    private ServerData selected;
    private boolean favourites;
    private int page,capacity;
    private final kiru.swing.ui.ListScroll listScroll=new kiru.swing.ui.ListScroll();
    private String previousQuery="";
    private volatile boolean closed;
    private FrontGeometry.Browser layout;
    public CompanionServersScreen(Screen parent){super(parent);this.parent=parent;}
    @Override protected void init(){
        String query=search==null?"":search.getValue(),address=selected==null?"":selected.ip;
        closed=false;super.init();nativeButtons.clear();
        for(var child:children())if(child instanceof AbstractButton button&&button.getMessage().getContents() instanceof TranslatableContents t)nativeButtons.put(t.getKey(),button);
        clearWidgets();layout=FrontGeometry.browser(width,height);var l=layout;
        addRenderableWidget(new FrontIconButton(l.listX(),l.y()+10,26,"arrow","Retour",this::onClose));
        addRenderableWidget(new FrontIconButton(l.x()+l.width()-42,l.y()+10,26,"nav_refresh",nativeButtons.get("selectServer.refresh")));
        nativeButton("selectServer.add",l.x()+l.width()-163,l.y()+10,112,false);
        search=addRenderableWidget(new EditBox(font,l.listX()+28,l.y()+54,l.listWidth()-40,19,Component.literal("Rechercher un serveur")));
        search.setBordered(false);search.setTextShadow(false);search.setMaxLength(128);search.setHint(FrontTheme.type("Rechercher un serveur ou une adresse",false));search.setTextColor(FrontTheme.TEXT);search.setValue(query);
        search.addFormatter((value,index)->FrontTheme.type(value,false).getVisualOrderText());
        local("Tous",l.listX(),l.y()+82,56,22,()->{favourites=false;page=0;listScroll.reset();});
        local("Favoris",l.listX()+62,l.y()+82,64,22,()->{favourites=true;page=0;listScroll.reset();});
        var direct=nativeButtons.get("selectServer.direct");
        int directWidth=l.listWidth()<420?94:142;
        if(direct!=null)addRenderableWidget(new FrontButton(l.listX()+l.listWidth()-directWidth,l.y()+82,directWidth,22,direct,false));
        var join=nativeButtons.get("selectServer.select");
        if(join!=null)addRenderableWidget(new FrontButton(l.listX()+l.listWidth()-142,l.footerY(),142,24,join,true));
        var edit=nativeButtons.get("selectServer.edit");var delete=nativeButtons.get("selectServer.delete");
        if(edit!=null)addRenderableWidget(new FrontIconButton(l.listX(),l.footerY(),24,"nav_edit",edit));
        if(delete!=null)addRenderableWidget(new FrontIconButton(l.listX()+30,l.footerY(),24,"nav_trash",delete));
        if(l.listWidth()>=420)local("Vue Minecraft",l.listX()+62,l.footerY(),100,24,this::vanilla);
        ServerData retained=null;for(int i=0;i<getServers().size();i++)if(getServers().get(i).ip.equals(address))retained=getServers().get(i);
        choose(retained);
        kiru.swing.web.WebUi.attach(this,this::webModel,this::webAction);
    }
    private com.google.gson.JsonObject webModel(){
        var model=kiru.swing.web.WebUi.page("servers","Vos serveurs","Le prochain départ est ici");var cards=new com.google.gson.JsonArray();var list=getServers();
        for(int i=0;i<list.size();i++){var data=list.get(i);ping(data);var item=kiru.swing.web.WebUi.object("id",Integer.toString(i),"label",data.name,"help",data.ip,"motd",data.motd==null?"":data.motd.getString(),"status",data.state()==ServerData.State.SUCCESSFUL?data.ping+" ms":status(data),"checked",FrontSettings.get().favourite(data.ip),"selected",data==selected,"online",data.state()==ServerData.State.SUCCESSFUL,"players",data.players==null?"":data.players.online()+" / "+data.players.max());byte[] icon=data.getIconBytes();if(icon!=null&&icon.length<262144)item.addProperty("image","data:image/png;base64,"+Base64.getEncoder().encodeToString(icon));cards.add(item);}model.add("cards",cards);
        var footer=new com.google.gson.JsonArray();for(String[] pair:new String[][]{{"selectServer.add","Ajouter un serveur"},{"selectServer.direct","Connexion directe"},{"selectServer.refresh","Actualiser"},{"selectServer.edit","Modifier"},{"selectServer.delete","Supprimer"},{"back","Retour"}})footer.add(kiru.swing.web.WebUi.object("id",pair[0],"label",pair[1],"disabled",(pair[0].equals("selectServer.edit")||pair[0].equals("selectServer.delete"))&&selected==null));model.add("footer",footer);return model;
    }
    private void webAction(String id,String value){
        if(id.equals("back")){onClose();return;}if(id.startsWith("join:")||id.startsWith("favorite:")||id.startsWith("select:")){int index=Integer.parseInt(id.substring(id.indexOf(':')+1));var list=getServers();if(index<0||index>=list.size())return;var data=list.get(index);if(id.startsWith("favorite:"))FrontSettings.get().toggle(data.ip);else{choose(data);if(id.startsWith("join:"))join(data);}return;}var button=nativeButtons.get(id);if(button!=null&&button.active)button.onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));
    }
    private void vanilla(){vanillaNext=true;minecraft.gui.setScreen(new JoinMultiplayerScreen(parent));}
    @Override public void resize(int width,int height){this.width=width;this.height=height;rebuildWidgets();}
    private Button local(String label,int x,int y,int w,int h,Runnable run){
        var nativeAction=Button.builder(Component.literal(label),b->run.run()).build();addRenderableWidget(new FrontButton(x,y,w,h,nativeAction,false));return nativeAction;
    }
    private void nativeButton(String key,int x,int y,int w,boolean primary){var b=nativeButtons.get(key);if(b!=null)addRenderableWidget(new FrontButton(x,y,w,22,b,primary));}
    private void choose(ServerData data){

        selected=data;if(serverSelectionList==null)return;
        var entry=serverSelectionList.children().stream().filter(e->e instanceof ServerSelectionList.OnlineServerEntry online&&online.getServerData()==data).findFirst().orElse(null);
        serverSelectionList.setSelected(entry);onSelectedChange();
    }
    private List<ServerData> filtered(){
        String query=search.getValue().strip().toLowerCase(Locale.ROOT);var result=new ArrayList<ServerData>();
        for(int i=0;i<getServers().size();i++){var data=getServers().get(i);if((!favourites||FrontSettings.get().favourite(data.ip))&&(query.isEmpty()||(data.name+" "+data.ip).toLowerCase(Locale.ROOT).contains(query)))result.add(data);}
        return FrontSettings.get().favouritesFirst(result,s->s.ip);
    }
    private void ping(ServerData data){
        if(!pinged.add(data))return;data.setState(ServerData.State.PINGING);
        PINGS.execute(()->{
            if(closed)return;
            try{getPinger().pingServer(data,()->minecraft.execute(()->net.minecraft.client.multiplayer.ServerList.saveSingleServer(data)),()->minecraft.execute(()->{if(!closed)data.setState(data.protocol==net.minecraft.SharedConstants.getCurrentVersion().protocolVersion()?ServerData.State.SUCCESSFUL:ServerData.State.INCOMPATIBLE);}),EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));}
            catch(Exception failure){minecraft.execute(()->{if(!closed){data.setState(ServerData.State.UNREACHABLE);data.motd=Component.literal("Serveur indisponible");}});}
            if(closed)getPinger().removeAll();
        });
    }
    private void icon(GuiGraphicsExtractor g,ServerData data,int x,int y,int size){
        byte[] bytes=data.getIconBytes();
        if(bytes!=null){
            var icon=icons.computeIfAbsent(data.ip,key->new Icon());int hash=Arrays.hashCode(bytes);
            if(icon.texture==null)icon.texture=FaviconTexture.forServer(minecraft.getTextureManager(),"minerite-companion/"+data.ip);
            if(icon.fingerprint!=hash){icon.fingerprint=hash;try{icon.texture.upload(com.mojang.blaze3d.platform.NativeImage.read(bytes));icon.ready=true;}catch(Exception ignored){icon.ready=false;}}
            if(icon.ready){g.blit(RenderPipelines.GUI_TEXTURED,icon.texture.textureLocation(),x,y,0,0,size,size,64,64,64,64);return;}
        }
        if(FrontSettings.address(data.ip).contains("minerite")){g.blit(RenderPipelines.GUI_TEXTURED,SERVER_MARK,x,y,0,0,size,size,64,64,64,64);return;}
        UiTheme.rounded(g,x,y,size,size,0xFF2C323B);String initial=data.name.isBlank()?"?":data.name.substring(0,1).toUpperCase(Locale.ROOT);
        FrontTheme.text(g,initial,x+size/3,y+size/3,size/33f,FrontTheme.MUTED,true);
    }
    @Override public void removed(){closed=true;pinged.clear();icons.values().forEach(Icon::close);icons.clear();super.removed();}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt){FrontTheme.background(g,false);}
    private String status(ServerData d){return switch(d.state()){case SUCCESSFUL->"En ligne";case INCOMPATIBLE->"Version différente";case UNREACHABLE->"Indisponible";default->"Vérification…";};}
    private int statusColor(ServerData d){return switch(d.state()){case SUCCESSFUL->0xFF88B9A2;case UNREACHABLE->FrontTheme.RED;default->FrontTheme.MUTED;};}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        var l=layout;
        FrontTheme.text(g,"Multijoueur",l.listX()+38,l.y()+17,l.listWidth()<420?.95f:1.2f,FrontTheme.TEXT,true);
        FrontTheme.surface(g,l.listX(),l.y()+48,l.listWidth(),28,0xDC111216);
        UiTheme.icon(g,"search",l.listX()+9,l.y()+56,13,FrontTheme.MUTED);
        UiTheme.rounded(g,l.listX()+(favourites?66:4),l.y()+107,favourites?56:48,2,UiTheme.ACCENT);
        String query=search.getValue().strip();if(!query.equals(previousQuery)){page=0;previousQuery=query;listScroll.reset();}
        var list=filtered();if(selected!=null&&!list.contains(selected))choose(null);
        capacity=l.rows();page=Math.clamp(page,0,Math.max(0,(list.size()-1)/capacity));rows.clear();
        int listHeight=l.rows()*l.rowHeight()-6,offset=listScroll.prepare(page,list.size(),1,l.rowHeight(),listHeight);
        int first=Math.max(0,offset/l.rowHeight());
        g.enableScissor(l.listX(),l.listY(),l.listX()+l.listWidth(),l.listY()+listHeight);
        try{for(int i=first;i<Math.min(list.size(),first+l.rows()+2);i++){
            var data=list.get(i);ping(data);int x=l.listX(),y=l.listY()+i*l.rowHeight()-offset,w=l.listWidth(),h=l.rowHeight()-6;
            boolean over=mx>=x&&mx<x+w&&my>=Math.max(y,l.listY())&&my<Math.min(y+h,l.listY()+listHeight);
            UiTheme.card(g,x,y,w,h,over?1:0,data==selected,UiTheme.ACCENT);
            if(data==selected)UiTheme.rounded(g,x,y+10,2,h-20,UiTheme.ACCENT);
            int size=h>=60?40:32;icon(g,data,x+12,y+(h-size)/2,size);
            int textX=x+size+26,right=112;
            FrontTheme.fit(g,data.name,textX,y+10,w-(textX-x)-right,1,FrontTheme.TEXT,true);
            if(data.motd!=null)motd(g,data.motd,textX,y+29,w-(textX-x)-right,h>=60?2:1,.8f);
            UiTheme.icon(g,"nav_star",x+w-23,y+10,14,FrontSettings.get().favourite(data.ip)?0xFFE7C888:0xFF686B74);
            String latency=data.state()==ServerData.State.SUCCESSFUL?data.ping+" ms":status(data);
            FrontTheme.fit(g,latency,x+w-100,y+h-16,88,.75f,statusColor(data),false);
            if(data.players!=null)FrontTheme.fit(g,data.players.online()+" / "+data.players.max(),x+w-100,y+28,80,.8f,FrontTheme.TEXT,false);
            rows.add(new Hit(x,y,w,h,data));
        }}finally{g.disableScissor();}
        listScroll.bar(g,l.listX()+l.listWidth()-2,l.listY(),listHeight);
        if(list.isEmpty()){
            FrontTheme.fit(g,favourites?"Aucun favori pour le moment":"Aucun serveur trouvé",l.listX()+12,l.listY()+22,l.listWidth()-24,1,FrontTheme.TEXT,true);
            FrontTheme.fit(g,favourites?"Utilisez l’étoile pour enregistrer un serveur.":"Ajoutez un serveur ou modifiez votre recherche.",l.listX()+12,l.listY()+44,l.listWidth()-24,.85f,FrontTheme.MUTED,false);
        }
        if(selected!=null&&l.listWidth()>500)FrontTheme.fit(g,selected.ip,l.listX()+176,l.footerY()+8,l.listWidth()-330,.8f,FrontTheme.MUTED,false);
        for(var child:children())if(child instanceof net.minecraft.client.gui.components.Renderable renderable)renderable.extractRenderState(g,mx,my,dt);
    }
    private void motd(GuiGraphicsExtractor g,Component text,int x,int y,int w,int lines,float scale){
        g.enableScissor(x,y,x+w,y+lines*11);try{
            int row=0;for(var line:font.split(text,(int)(w/scale))){if(row>=lines)break;g.pose().pushMatrix();g.pose().translate(x,y+row*11);g.pose().scale(scale,scale);g.text(font,line,0,0,FrontTheme.MUTED,false);g.pose().popMatrix();row++;}
        }finally{g.disableScissor();}
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        for(var row:rows)if(event.y()>=layout.listY()&&event.y()<layout.listY()+layout.rows()*layout.rowHeight()-6&&row.contains(event.x(),event.y())&&event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){
            search.setFocused(false);setFocused(null);if(event.x()>=row.x()+row.w()-34){FrontSettings.get().toggle(row.server().ip);return true;}
            boolean same=selected==row.server();choose(row.server());if(twice&&same)join(row.server());return true;
        }
        for(var child:children())if(child.mouseClicked(event,twice)){setFocused(child);setDragging(event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);return true;}search.setFocused(false);setFocused(null);return false;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){if(vertical==0||mx<layout.listX()||mx>=layout.listX()+layout.listWidth()||my<layout.listY()||my>=layout.listY()+layout.rows()*layout.rowHeight()-6)return false;page=listScroll.wheel(vertical);return true;}
    @Override public boolean keyPressed(KeyEvent event){
        if(kiru.swing.ui.NativeSearch.shortcut(this,event,search))return true;
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_F6){vanilla();return true;}
        if(search.isFocused()){if(event.isEscape()){search.setFocused(false);setFocused(null);return true;}return search.keyPressed(event);}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_RETURN&&selected!=null){join(selected);return true;}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_DOWN||event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_UP){var list=filtered();if(!list.isEmpty()){int at=list.indexOf(selected),next=Math.clamp(at+(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_DOWN?1:-1),0,list.size()-1);choose(list.get(next));page=next/Math.max(1,capacity);}return true;}
        if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP||event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN){page+=event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP?-1:1;return true;}
        return super.keyPressed(event);
    }
}
