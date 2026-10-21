package kiru.swing.appearance;
import java.util.function.Consumer;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class ColourPickerScreen extends Screen {
 private final Screen parent;private final Consumer<String> complete;private float hue,saturation,brightness;private int x,y,w,h,pickerX,pickerY,pickerW,pickerH,drag;
 public ColourPickerScreen(Screen parent,String hex,Consumer<String> complete){super(kiru.swing.i18n.FrenchUI.component("Choose colour"));this.parent=parent;this.complete=complete;var c=new java.awt.Color(Integer.parseInt(OreStyle.hex(hex,"555555"),16));var hsv=java.awt.Color.RGBtoHSB(c.getRed(),c.getGreen(),c.getBlue(),null);hue=hsv[0];saturation=hsv[1];brightness=hsv[2];}
 @Override protected void init(){w=Math.min(430,width-20);h=Math.min(330,height-20);x=(width-w)/2;y=(height-h)/2;pickerX=x+16;pickerY=y+57;pickerW=w-90;pickerH=h-125;addRenderableWidget(new StatsScreen.FlatButton(x+16,y+h-30,(w-40)/2,"Use colour",()->{complete.accept(hex());onClose();}));addRenderableWidget(new StatsScreen.FlatButton(x+24+(w-40)/2,y+h-30,(w-40)/2,"Cancel",this::onClose));}
 private String hex(){return String.format(java.util.Locale.ROOT,"%06X",java.awt.Color.HSBtoRGB(hue,saturation,brightness)&0xFFFFFF);}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){UiTheme.screen(g,x,y,w,h);UiTheme.menuTitle(g,font,"Choose colour",x+16,y+15,1.25f,UiTheme.TEXT);UiTheme.menuTitle(g,font,"Drag to adjust hue, saturation and brightness",x+16,y+35,.8f,UiTheme.MUTED);for(int a=0;a<pickerW;a+=3)for(int b=0;b<pickerH;b+=3)g.fill(pickerX+a,pickerY+b,pickerX+Math.min(pickerW,a+3),pickerY+Math.min(pickerH,b+3),java.awt.Color.HSBtoRGB(hue,a/(float)Math.max(1,pickerW-1),1-b/(float)Math.max(1,pickerH-1)));int cx=pickerX+(int)(saturation*pickerW),cy=pickerY+(int)((1-brightness)*pickerH);g.outline(cx-3,cy-3,7,7,0xFFFFFFFF);for(int a=0;a<pickerW;a+=3)g.fill(pickerX+a,pickerY+pickerH+10,pickerX+Math.min(pickerW,a+3),pickerY+pickerH+22,java.awt.Color.HSBtoRGB(a/(float)Math.max(1,pickerW-1),1,1));g.outline(pickerX+(int)(hue*pickerW)-2,pickerY+pickerH+8,5,16,0xFFFFFFFF);UiTheme.rounded(g,x+w-62,pickerY,46,46,0xFF000000|Integer.parseInt(hex(),16));UiTheme.menuTitle(g,font,"#"+hex(),x+w-64,pickerY+56,.75f,UiTheme.TEXT);super.extractRenderState(g,mx,my,dt);}
 private void pick(double mx,double my){if(drag==1){saturation=(float)Math.clamp((mx-pickerX)/pickerW,0,1);brightness=1-(float)Math.clamp((my-pickerY)/pickerH,0,1);}else hue=(float)Math.clamp((mx-pickerX)/pickerW,0,1);}
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e,boolean twice){if(super.mouseClicked(e,twice))return true;if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&e.x()>=pickerX&&e.x()<pickerX+pickerW){if(e.y()>=pickerY&&e.y()<pickerY+pickerH)drag=1;else if(e.y()>=pickerY+pickerH+8&&e.y()<pickerY+pickerH+24)drag=2;if(drag!=0){pick(e.x(),e.y());return true;}}return false;}
 @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){if(drag!=0){pick(e.x(),e.y());return true;}return super.mouseDragged(e,dx,dy);}
 @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e){if(drag!=0){drag=0;return true;}return super.mouseReleased(e);}
 @Override public void onClose(){minecraft.gui.setScreen(parent);}
 @Override public boolean isPauseScreen(){return false;}
}
