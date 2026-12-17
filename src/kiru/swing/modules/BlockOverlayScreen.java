package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.hud.UiTheme;
import kiru.swing.appearance.ColourPickerScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class BlockOverlayScreen extends SettingsScreen {
    public BlockOverlayScreen(){super("Block overlay","Style the block under your crosshair");}
    private BlockOverlaySettings s(){return BlockOverlay.settings();}
    private void save(){s().sanitize();ModuleSettings.save();}
    @Override protected void describe(){
        group("Style");
        toggle("Enabled","Turning this off restores Minecraft's outline",()->s().enabled,()->{s().enabled=!s().enabled;save();});
        choice("Overlay style","Choisissez directement ce qui entoure le bloc",java.util.List.of("Contour","Remplissage","Les deux"),()->s().style.ordinal(),index->{s().style=BlockOverlaySettings.Style.values()[index];save();});
        toggle("Full cube","Off follows the block's actual selection shape",()->s().fullCube,()->{s().fullCube=!s().fullCube;save();});
        toggle("Only while mining","Show only while your mining input is held",()->s().onlyMining,()->{s().onlyMining=!s().onlyMining;save();});
        action("Toggle shortcut","Assign a key in Kiru's keybind manager",()->"Keybinds",()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.block_overlay")));
        group("Border");
        action("Border colour","Open the visual colour picker",()->"#"+s().borderHex,()->minecraft.gui.setScreen(new ColourPickerScreen(this,s().borderHex,v->{s().borderHex=v;save();})));
        field("Border hex","Use #RRGGBB; used in Static colour mode",()->s().borderHex,v->hex(false,v));
        sliderDefault("Border opacity",85);slider("Border opacity","Independent from fill transparency",()->s().borderOpacity*100,0,100,"%",v->{s().borderOpacity=v/100;save();});
        sliderDefault("Border width",2);slider("Border width","Line thickness in screen pixels",()->s().lineWidth,1,8," px",v->{s().lineWidth=v;save();});
        group("Fill");
        toggle("Match border colour","Use the same static colour for both channels",()->s().matchFill,()->{s().matchFill=!s().matchFill;save();});
        action("Fill colour","Choosing a colour unlinks it from the border",()->"#"+(s().matchFill?s().borderHex:s().fillHex),()->minecraft.gui.setScreen(new ColourPickerScreen(this,s().matchFill?s().borderHex:s().fillHex,v->{s().fillHex=v;s().matchFill=false;save();})));
        field("Fill hex","Use #RRGGBB; sets a separate fill colour",()->s().fillHex,v->hex(true,v));
        sliderDefault("Fill opacity",20);slider("Fill opacity","Tint strength on the block faces",()->s().fillOpacity*100,0,100,"%",v->{s().fillOpacity=v/100;save();});
        group("Animation");
        choice("Colour mode","Couleur fixe, changement uniforme ou dégradé animé",java.util.List.of("Fixe","Chroma","Arc-en-ciel"),()->s().colourMode.ordinal(),index->{s().colourMode=BlockOverlaySettings.ColourMode.values()[index];save();});
        sliderDefault("Rainbow cycle",6);slider("Rainbow cycle","Seconds for a full colour cycle",()->s().rainbowSeconds,1,30," s",v->{s().rainbowSeconds=v;save();});
        sliderDefault("Saturation",80);slider("Saturation","Lower values produce softer pastel colours",()->s().saturation*100,0,100,"%",v->{s().saturation=v/100;save();});
        sliderDefault("Brightness",100);slider("Brightness","Brightness of Chroma and Rainbow colours",()->s().brightness*100,0,100,"%",v->{s().brightness=v/100;save();});
        sliderDefault("Rainbow spread",20);slider("Rainbow spread","Colour variation across the block",()->s().spread*100,0,100,"%",v->{s().spread=v/100;save();});
        toggle("Opacity pulse","Smoothly breathe between minimum and full opacity",()->s().pulse,()->{s().pulse=!s().pulse;save();});
        sliderDefault("Pulse cycle",2);slider("Pulse cycle","Length of one breathing cycle",()->s().pulseSeconds,.5,10," s",v->{s().pulseSeconds=v;save();});
        sliderDefault("Pulse minimum",40);slider("Pulse minimum","Lowest fraction of your configured opacity",()->s().pulseMinimum*100,0,100,"%",v->{s().pulseMinimum=v/100;save();});
        group("Presets");
        action("Clean white","Thin white border and a subtle fill",()->"Apply",()->preset(0));
        action("Ice blue","Soft blue fill with a bright border",()->"Apply",()->preset(1));
        action("Rose","Pink border with a gentle matching fill",()->"Apply",()->preset(2));
        action("Chroma","Smooth changing colour across the whole block",()->"Apply",()->preset(3));
        action("Rainbow","Moving colour gradient along the block",()->"Apply",()->preset(4));
        action("Reset settings","Restore the overlay defaults",()->"Reset",()->{ModuleSettings.data.blockOverlay=new BlockOverlaySettings();save();message="Overlay reset";});
    }
    private void hex(boolean fill,String value){String clean=value.strip().replace("#","");if(!clean.matches("[0-9a-fA-F]{6}")){message="Enter six hex digits / e.g. 91BCFF";return;}if(fill){s().fillHex=BlockOverlayColours.hex(value,s().fillHex);s().matchFill=false;}else s().borderHex=BlockOverlayColours.hex(value,s().borderHex);save();message="Colour saved";}
    private void preset(int preset){var next=new BlockOverlaySettings();next.enabled=s().enabled;next.fullCube=s().fullCube;next.onlyMining=s().onlyMining;
        if(preset==0){next.borderHex="FFFFFF";next.fillOpacity=.1;next.lineWidth=1;}
        if(preset==1){next.borderHex="91DFFF";next.fillOpacity=.18;}
        if(preset==2){next.borderHex="F8A5CE";next.fillOpacity=.15;}
        if(preset==3)next.colourMode=BlockOverlaySettings.ColourMode.CHROMA;
        if(preset==4)next.colourMode=BlockOverlaySettings.ColourMode.RAINBOW;
        ModuleSettings.data.blockOverlay=next;save();message="Preset applied";
    }
    @Override protected boolean hasNativePreview(){return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);if(kiru.swing.web.WebUi.active(this))return;if(menu.rail()==0||menu.height()<390)return;
        int x=menu.x()+20,y=menu.y()+218;UiTheme.menuTitle(g,font,"LIVE COLOUR",x,y,.7f,UiTheme.MUTED);double time=System.nanoTime()/1e9;
        int[][] top={{50,0},{91,22},{50,44},{9,22}},left={{9,22},{50,44},{50,90},{9,68}},right={{50,44},{91,22},{91,68},{50,90}};
        if(s().style!=BlockOverlaySettings.Style.BORDER){polygon(g,x,y+17,top,BlockOverlayColours.colour(s(),true,time,0,1,0));polygon(g,x,y+17,left,BlockOverlayColours.colour(s(),true,time,0,.5,.5));polygon(g,x,y+17,right,BlockOverlayColours.colour(s(),true,time,1,.5,.5));}
        if(s().style!=BlockOverlaySettings.Style.FILLED){int[][] edges={{50,0,91,22},{91,22,91,68},{91,68,50,90},{50,90,9,68},{9,68,9,22},{9,22,50,0},{9,22,50,44},{91,22,50,44},{50,44,50,90}};for(var edge:edges){int length=Math.max(Math.abs(edge[2]-edge[0]),Math.abs(edge[3]-edge[1]));for(int i=0;i<=length;i++){int px=edge[0]+(edge[2]-edge[0])*i/length,py=edge[1]+(edge[3]-edge[1])*i/length;int thick=Math.max(1,(int)Math.round(s().lineWidth/2));g.fill(x+px,y+17+py,x+px+thick,y+17+py+thick,BlockOverlayColours.colour(s(),false,time,px/100.0,py/100.0,0));}}}
        UiTheme.menuTitle(g,font,s().enabled?"Targeted block only":"Module is off",x,y+118,.7f,UiTheme.MUTED);
    }
    @Override protected com.google.gson.JsonObject webPreview(){return kiru.swing.web.WebUi.object("type","block","title","Aperçu du bloc ciblé","border",s().borderHex,"fill",s().matchFill?s().borderHex:s().fillHex,"borderOpacity",s().borderOpacity,"fillOpacity",s().fillOpacity,"width",s().lineWidth,"mode",s().style.name(),"animation",s().colourMode.name(),"cycle",s().rainbowSeconds);}
    private static void polygon(GuiGraphicsExtractor g,int x,int y,int[][] points,int colour){
        for(int row=0;row<=90;row++){double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;for(int i=0;i<points.length;i++){var a=points[i];var b=points[(i+1)%points.length];if((a[1]<=row&&b[1]>row)||(b[1]<=row&&a[1]>row)){double px=a[0]+(row-a[1])*(b[0]-a[0])/(double)(b[1]-a[1]);min=Math.min(min,px);max=Math.max(max,px);}}if(min<max)g.fill(x+(int)min,y+row,x+(int)Math.ceil(max),y+row+1,colour);}
    }
}
