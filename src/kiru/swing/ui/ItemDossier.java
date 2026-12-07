package kiru.swing.ui;

import java.util.ArrayList;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.mixin.TooltipTextAccess;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public final class ItemDossier {
    private record Line(FormattedCharSequence text,String plain,int width,int height){}
    private final List<Line> lines;
    public final DossierLayout.Plan layout;
    private ItemDossier(List<Line> lines,DossierLayout.Plan layout){this.lines=lines;this.layout=layout;}
    public static ItemDossier fromLore(Font font,List<net.minecraft.network.chat.Component> lore,ItemStack stack){
        return create(font,lore.stream().map(line->(ClientTooltipComponent)new ClientTextTooltip(line.getVisualOrderText())).toList(),stack);
    }
    public static ItemDossier create(Font font,List<ClientTooltipComponent> components,ItemStack stack){
        if(stack.isEmpty()||components.isEmpty()||components.size()<4&&!stack.is(net.minecraft.tags.ItemTags.PICKAXES)||components.stream().anyMatch(line->!(line instanceof TooltipTextAccess)))return null;
        var lines=new ArrayList<Line>();var source=new ArrayList<DossierLayout.Source>();
        for(int i=0;i<components.size();i++){
            var component=components.get(i);var sequence=RpgSurfaces.dossier(((TooltipTextAccess)component).companion$text());
            var text=new StringBuilder();sequence.accept((index,style,code)->{text.appendCodePoint(code);return true;});
            var line=new Line(sequence,text.toString(),font.width(sequence),component.getHeight(font));
            lines.add(line);source.add(new DossierLayout.Source(i,line.plain(),line.width(),line.height()));
        }
        if(!lines.getFirst().plain().equals(stack.getHoverName().getString()))return null;
        return new ItemDossier(List.copyOf(lines),DossierLayout.arrange(source,280));
    }
    private static void caption(GuiGraphicsExtractor g,Font font,String label,int x,int y,int color){g.text(font,RpgSurfaces.caption(label),x,y,color,false);}
    private static net.minecraft.world.item.Item enchantmentIcon(String name){
        String value=kiru.swing.menus.MenuRules.normalize(name);
        if(value.startsWith("fortune"))return net.minecraft.world.item.Items.EMERALD;
        if(value.startsWith("efficiency")||value.startsWith("efficacite"))return net.minecraft.world.item.Items.REDSTONE;
        if(value.startsWith("autoloot"))return net.minecraft.world.item.Items.HOPPER;
        if(value.startsWith("minage"))return net.minecraft.world.item.Items.IRON_PICKAXE;
        if(value.startsWith("autosell"))return net.minecraft.world.item.Items.GOLD_INGOT;
        if(value.startsWith("grappin"))return net.minecraft.world.item.Items.FISHING_ROD;
        return net.minecraft.world.item.Items.ENCHANTED_BOOK;
    }
    public void draw(GuiGraphicsExtractor g,Font font,ItemStack stack,int accent,float opacity){
        int width=layout.width();
        RpgSurfaces.frame(g,0,0,width,layout.height(),accent,opacity);
        UiTheme.roundedRaw(g,ClientSkin.GAP,ClientSkin.GAP,width-2*ClientSkin.GAP,52,UiTheme.alpha(UiOptions.current.tint(ClientSkin.RAISED),opacity));
        if(layout.showcase())RpgSurfaces.showcase(g,stack,12,61,124,108,accent);
        else{g.pose().pushMatrix();g.pose().translate(20,12);g.pose().scale(3,3);g.item(stack,0,0);g.pose().popMatrix();}
        caption(g,font,stack.is(net.minecraft.tags.ItemTags.PICKAXES)?"PIOCHE DE MINAGE":"FICHE D’OBJET",layout.showcase()?18:88,13,UiTheme.alpha(accent,opacity));
        if(stack.getCount()>1)caption(g,font,"× "+stack.getCount(),88,48,UiTheme.alpha(UiTheme.MUTED,opacity));
        if(!layout.showcase())g.fill(18,67,width-18,68,UiTheme.alpha(UiTheme.LINE,opacity));
        for(var label:layout.enchantLabels()){
            caption(g,font,"ENCHANTEMENTS",label.x(),label.y(),UiTheme.alpha(UiTheme.MUTED,opacity));
            int offset=label.x()+font.width(RpgSurfaces.caption("ENCHANTEMENTS"))+10;
            if(offset<width-18)g.fill(offset,label.y()+5,width-18,label.y()+6,UiTheme.alpha(UiTheme.LINE,opacity));
        }
        for(var row:layout.rows()){
            var line=lines.get(row.index());int tx=row.x(),ty=row.y();
            if(row.kind()==LoreSections.Kind.ENCHANTMENT){
                g.pose().pushMatrix();g.pose().translate(tx,ty-1);g.pose().scale(.75f,.75f);g.item(enchantmentIcon(line.plain()).getDefaultInstance(),0,0);g.pose().popMatrix();tx+=17;
            }else if(row.kind()==LoreSections.Kind.STAT){
                UiTheme.roundedRaw(g,10,ty-2,width-20,row.height()-2,UiTheme.alpha(UiOptions.current.tint(ClientSkin.RAISED),opacity));
                ty+=4;
                var progress=LoreSections.progress(line.plain());
                if(progress.isPresent()&&progress.getAsDouble()==1)caption(g,font,"MAX",width-18-font.width(RpgSurfaces.caption("MAX")),ty,UiTheme.alpha(accent,opacity));
                boolean nativeBar=row.index()+1<lines.size()&&(lines.get(row.index()+1).plain().contains("MAX")||lines.get(row.index()+1).plain().codePoints().anyMatch(code->Character.getType(code)==Character.PRIVATE_USE||code>=0x2580&&code<=0x259F));
                if(progress.isPresent()&&!nativeBar){
                    int barY=row.y()+row.height()-6;
                    g.fill(18,barY,width-18,barY+2,UiTheme.alpha(UiTheme.LINE,opacity));
                    g.fill(18,barY,18+(int)((width-36)*progress.getAsDouble()),barY+2,UiTheme.alpha(accent,opacity));
                }
            }else if(row.kind()==LoreSections.Kind.ACTION){
                g.fill(18,ty-5,width-18,ty-4,UiTheme.alpha(UiTheme.LINE,opacity));ty+=3;
            }
            if(row.kind()==LoreSections.Kind.SEPARATOR){
                if(!line.plain().isBlank())g.fill(18,ty+2,width-18,ty+3,UiTheme.alpha(UiTheme.LINE,opacity));
                continue;
            }
            if(row.kind()==LoreSections.Kind.REQUIREMENT&&layout.objectives()>0&&line.plain().toLowerCase(java.util.Locale.ROOT).contains("objectif")){
                String count=layout.completed()+" / "+layout.objectives();int countWidth=font.width(RpgSurfaces.caption(count));
                if(line.width()+countWidth+12<=row.width())caption(g,font,count,width-18-countWidth,ty,UiTheme.alpha(accent,opacity));
            }
            float scale=row.index()==0?1.25f:row.kind()==LoreSections.Kind.ENCHANTMENT?Math.min(1,(row.width()-17f)/Math.max(1,line.width())):1;
            g.pose().pushMatrix();g.pose().translate(tx,ty);g.pose().scale(scale,scale);g.text(font,line.text(),0,0,UiTheme.TEXT,false);g.pose().popMatrix();
        }
    }
}
