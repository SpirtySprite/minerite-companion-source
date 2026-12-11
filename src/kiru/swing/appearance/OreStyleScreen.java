package kiru.swing.appearance;
import java.util.List;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class OreStyleScreen extends SettingsScreen {
 private final OreAppearanceScreen parent;private final OreAppearanceData draft;private final OreAppearanceScreen.Row row;private final List<OreAppearanceScreen.Row> listed;
 public OreStyleScreen(OreAppearanceScreen parent,OreAppearanceData draft,OreAppearanceScreen.Row row,List<OreAppearanceScreen.Row> listed){super(row.name(),"Independent world texture and inventory icon");this.parent=parent;this.draft=draft;this.row=row;this.listed=List.copyOf(listed);}
 private OreAppearanceData.Entry entry(){return draft.entries.computeIfAbsent(row.key(),k->new OreAppearanceData.Entry());}
 @Override protected void describe(){
  group("World block");style(entry().block,"block");group("Inventory icon");style(entry().icon,"icon");
  group("Copy / reset");action("Copy world style","Apply this world style to the filtered block list",()->"Copy",()->{for(var other:listed)draft.entries.computeIfAbsent(other.key(),k->new OreAppearanceData.Entry()).block=entry().block.copy();message="World style copied to "+listed.size()+" blocks";});
  action("Copy icon style","Apply this icon style to the filtered block list",()->"Copy",()->{for(var other:listed)draft.entries.computeIfAbsent(other.key(),k->new OreAppearanceData.Entry()).icon=entry().icon.copy();message="Icon style copied to "+listed.size()+" blocks";});
  action("Reset this block","Restore both channels to the server pack",()->"Reset",()->{draft.entries.remove(row.key());message="Block and icon reset";});
  action("Back to blocks","Review the list and apply your changes",()->"Back",this::onClose);
 }
 private void style(OreStyle style,String channel){
  choice("Texture style","Choose the source or appearance",List.of("Pack serveur","Original","Uni","Bordure","Teinte"),
      ()->style.mode.ordinal(),index->style.mode=OreStyle.Mode.values()[index]);
  action("Fill colour","Choose a colour with the visual picker",()->"#"+style.color,()->minecraft.gui.setScreen(new ColourPickerScreen(this,style.color,v->style.color=v)));
  field("Fill hex","Six hexadecimal digits",()->style.color,v->{if(v.replace("#","").matches("[0-9a-fA-F]{6}"))style.color=OreStyle.hex(v,style.color);});
  action("Border colour","Used by the bordered block style",()->"#"+style.border,()->minecraft.gui.setScreen(new ColourPickerScreen(this,style.border,v->style.border=v)));
  field("Border hex","Six hexadecimal digits",()->style.border,v->{if(v.replace("#","").matches("[0-9a-fA-F]{6}"))style.border=OreStyle.hex(v,style.border);});
  var fills=List.of("65D9F2","EE78BF","F5CB62","55585E");var borders=List.of("9BECFC","FFA5DA","FFE5A4","696D74");
  action("Colour preset","Appliquer une paire de couleurs",()->"Choisir",()->minecraft.gui.setScreen(
      new kiru.swing.ui.SettingChoiceScreen(this,"Palette","Remplissage et bordure",List.of("Bleu","Rose","Or","Gris"),fills.indexOf(style.color),i->{style.color=fills.get(i);style.border=borders.get(i);})));
 }
 @Override public void onClose(){minecraft.gui.setScreen(parent);}
 @Override protected String backLabel(){return "Retour aux minerais";}
 @Override protected String defaultStatus(){return "Draft / apply from the block list";}
 private java.awt.image.BufferedImage source;
 private boolean sourceRead;private String previewKey="",previewImage="";
 private java.awt.image.BufferedImage originalPixels(){
  if(!sourceRead){sourceRead=true;if(row.texture()!=null)try(var input=minecraft.getResourceManager().getResource(row.texture()).orElseThrow().open()){source=javax.imageio.ImageIO.read(input);}catch(Exception ignored){}}
  return source;
 }
 @Override protected com.google.gson.JsonObject webPreview(){
  var style=currentGroup()==1?entry().icon:entry().block;String key=new com.google.gson.Gson().toJson(style);if(!key.equals(previewKey)){previewKey=key;java.awt.image.BufferedImage image=style.mode==OreStyle.Mode.SOLID||style.mode==OreStyle.Mode.BORDERED?OreTexturePixels.flat(style):style.mode==OreStyle.Mode.TINTED&&originalPixels()!=null?OreTexturePixels.tint(originalPixels(),style):originalPixels();previewImage="";if(image!=null)try(var bytes=new java.io.ByteArrayOutputStream()){javax.imageio.ImageIO.write(image,"png",bytes);previewImage=java.util.Base64.getEncoder().encodeToString(bytes.toByteArray());}catch(Exception ignored){}}
  return kiru.swing.web.WebUi.object("type","ore","title",currentGroup()==1?"Aperçu de l’objet":"Aperçu du minerai","image",previewImage);
 }
 @Override protected boolean hasNativePreview(){return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
  super.extractRenderState(g,mx,my,dt);if(kiru.swing.web.WebUi.active(this))return;if(menu.rail()==0||menu.height()<350)return;
  int x=menu.x()+20,y=menu.y()+194;
  UiTheme.menuTitle(g,font,currentGroup()==1?"ICON PREVIEW":"BLOCK PREVIEW",x,y,.7f,UiTheme.MUTED);
  var style=currentGroup()==1?entry().icon:entry().block;
  UiTheme.surface(g,x,y+17,100,78,false);
  java.awt.image.BufferedImage pixels=null;
  if(style.mode==OreStyle.Mode.SOLID||style.mode==OreStyle.Mode.BORDERED)pixels=OreTexturePixels.flat(style);
  else if(style.mode==OreStyle.Mode.TINTED&&originalPixels()!=null)pixels=OreTexturePixels.tint(originalPixels(),style);
  if(pixels!=null){for(int iy=0;iy<16;iy++)for(int ix=0;ix<16;ix++){
   int pixel=pixels.getRGB(ix*pixels.getWidth()/16,iy*Math.min(pixels.getWidth(),pixels.getHeight())/16);
   g.fill(x+26+ix*3,y+32+iy*3,x+29+ix*3,y+35+iy*3,pixel);
  }}else{g.pose().pushMatrix();g.pose().translate(x+26,y+32);g.pose().scale(3,3);g.item(row.original(),0,0);g.pose().popMatrix();}
  UiTheme.menuTitle(g,font,"Apply from the block list",x,y+104,.65f,UiTheme.MUTED);
 }
}
