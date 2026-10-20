package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
public final class RarityScreen extends SettingsScreen {
 public RarityScreen(){super("Rarity outlines","A quiet outline around each item's inventory slot");}
 @Override protected void describe(){
  var s=ModuleSettings.data;group("Bordures");
  toggle("Show rarity outlines","Colours follow the item's model, name and lore",()->s.rarityOutlines,()->{s.rarityOutlines=!s.rarityOutlines;ModuleSettings.save();});
  toggle("Contour fin","Laisser un espace entre les cases voisines",()->s.rarityBorder,()->{s.rarityBorder=!s.rarityBorder;ModuleSettings.save();});
  sliderDefault("Intensité des bordures",75);slider("Intensité des bordures","Opacité du contour de chaque objet",()->s.rarityBorderOpacity*100,0,100,"%",v->{s.rarityBorderOpacity=v/100;ModuleSettings.save();});
  sliderDefault("Saturation des bordures",65);slider("Saturation des bordures","Des couleurs atténuées aux couleurs de rareté complètes",()->s.rarityMuted*100,0,100,"%",v->{s.rarityMuted=v/100;ModuleSettings.save();});
  group("Survol et sélection");
  toggle("Coins au survol","Renforcer légèrement les quatre coins de la case survolée",()->s.rarityHoverCorners,()->{s.rarityHoverCorners=!s.rarityHoverCorners;ModuleSettings.save();});
  toggle("Fond de sélection","Teinte légère sous l’objet survolé ou tenu en main",()->s.raritySelectedFill,()->{s.raritySelectedFill=!s.raritySelectedFill;ModuleSettings.save();});
  sliderDefault("Intensité du fond",7);slider("Intensité du fond","Conserver les textures et les quantités bien visibles",()->s.rarityFillOpacity*100,0,30,"%",v->{s.rarityFillOpacity=v/100;ModuleSettings.save();});
  group("Aperçu");info("Couleurs des raretés","Les noms, modèles et descriptions du serveur déterminent la couleur",()->"En direct");
 }
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){super.extractRenderState(g,mx,my,dt);if(currentGroup()!=2)return;String[] names={"Common","Uncommon","Rare","Epic","Legendary","Mythical"};int cell=menu.contentWidth()/2;for(int i=0;i<6;i++){int x=menu.contentX()+i%2*cell,y=menu.contentY()+48+i/2*29;if(y+22>menu.contentY()+menu.contentHeight())break;UiTheme.rounded(g,x,y,20,20,0xFF242424);RarityOutlines.drawSlot(g,x+2,y+2,RarityRules.color(names[i]),mx>=x&&mx<x+20&&my>=y&&my<y+20,i==4);UiTheme.menuTitle(g,font,names[i],x+26,y+6,.85f,UiTheme.TEXT);}}
}
