package kiru.swing.craft;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.*;
import kiru.swing.hud.ServerBossAccess;
import kiru.swing.hud.UiTheme;
import kiru.swing.stats.StatsScreen;
import kiru.swing.web.WebUi;
import kiru.swing.wiki.WikiLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.DisplaySlot;

public final class PrestigeScreen extends Screen {
    private final Screen parent;
    private final PrestigePlan planner=new PrestigePlan(WikiLibrary.catalog());
    private int rank=-1,tier=-1,manualRank=-1,manualTier=-1,ticks,tab,offset;
    private boolean inventoryOnly;
    private long balance;
    private JsonObject model;
    private final List<String> lines=new ArrayList<>();
    private int x,y,w,h;

    public PrestigeScreen(Screen parent){
        super(Component.literal("Prochain prestige"));
        this.parent=parent;
    }
    private int pick(ItemStack stack){
        if(stack.isEmpty())return -1;
        return planner.pickaxe(Objects.toString(stack.get(DataComponents.ITEM_MODEL),""),CraftRecipes.withGlyphs(stack.getHoverName().getString(),kiru.swing.modules.RarityOutlines.glyphNames()));
    }
    private ItemStack detect(){
        rank=tier=-1;balance=-1;
        var player=minecraft.player;
        if(player==null||minecraft.level==null)return ItemStack.EMPTY;
        if(minecraft.gui.hud.getBossOverlay() instanceof ServerBossAccess access){
            for(var event:access.companion$events()){
                String line=event.getName().getString();
                if(rank<0)rank=PrestigePlan.rank(line);
                if(balance<0)balance=PrestigePlan.coins(line);
            }
        }
        var board=minecraft.level.getScoreboard();
        var objective=board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if(rank<0&&objective!=null)for(var entry:board.listPlayerScores(objective)){
            if(entry.isHidden())continue;
            rank=PrestigePlan.rank(entry.ownerName().getString());
            if(rank>=0)break;
        }
        ItemStack tool=player.getMainHandItem();
        tier=pick(tool);
        if(tier>=0)return tool;
        for(int i=0;i<=36;i++){
            ItemStack item=i==36?player.getOffhandItem():player.getInventory().getItem(i);
            int found=pick(item);
            if(found<0)continue;
            if(tier>=0&&found!=tier){tier=-1;return ItemStack.EMPTY;}
            tier=found;tool=item;
        }
        return tier<0?ItemStack.EMPTY:tool;
    }
    @Override protected void init(){
        w=Math.min(620,width-12);h=Math.min(400,height-12);x=(width-w)/2;y=(height-h)/2;
        String[] controls={"P−","P+","Pioche −","Pioche +","Auto","Retour"};
        String[] actions={"rank-","rank+","tier-","tier+","auto","back"};
        for(int i=0;i<actions.length;i++)add(controls[i],actions[i],i,6,6);
        String[] tabs={"Brut","Crafts","Étapes","Sources"};
        for(int i=0;i<tabs.length;i++)add(tabs[i],"tab"+i,i,4,50);
        add("‹","prev",0,3,h-26);add("Stockages","storage",1,3,h-26);add("›","next",2,3,h-26);
        refresh();
        WebUi.attach(this,()->model,(id,value)->act(id),id->ItemStack.EMPTY);
    }
    private void add(String label,String id,int i,int count,int top){
        int cell=(w-10)/count;
        addRenderableWidget(new StatsScreen.FlatButton(x+6+cell*i,y+top,cell-2,label,()->act(id)));
    }
    private void act(String id){
        switch(id){
            case "back" -> {onClose();return;}
            case "storage" -> {minecraft.gui.setScreen(new StorageScreen(this));return;}
            case "extra" -> {minecraft.gui.setScreen(new ExtraOwnedScreen(this));return;}
            case "auto" -> manualRank=manualTier=-1;
            case "stock" -> inventoryOnly=!inventoryOnly;
            case "rank-","rank+" -> manualRank=Math.clamp(rank+(id.endsWith("+")?1:-1),0,10);
            case "tier-","tier+" -> manualTier=Math.clamp(tier+(id.endsWith("+")?1:-1),0,planner.tiers().size()-1);
            case "tab0","tab1","tab2","tab3" -> tab=id.charAt(3)-'0';
            case "prev" -> {offset=Math.max(0,offset-capacity());return;}
            case "next" -> {if(offset+capacity()<lines.size())offset+=capacity();return;}
            default -> {return;}
        }
        offset=0;refresh();
    }
    private static String num(long value){return String.format(Locale.FRANCE,"%,d",value);}
    private static String label(String id){
        return switch(id){
            case "gold" -> "Lingots d’or";
            case "scrap" -> "Fragments de netherite";
            case "gold_block" -> "Blocs d’or";
            case "netherite" -> "Lingots de netherite";
            default -> {
                String tier=id.substring(0,id.lastIndexOf('_')).replace('_',' ');
                tier=switch(tier){
                    case "legendaire" -> "légendaire";
                    case "celeste" -> "céleste";
                    case "nebullyth" -> "nébullyth";
                    case "epique" -> "épique";
                    case "elite" -> "élite";
                    default -> tier;
                };
                yield id.equals("commun_ore")?"Émeraudes communes":
                    (id.endsWith("_ingot")?"Lingots · ":id.endsWith("_ore")?"Minerais · ":"Fragments · ")+tier;
            }
        };
    }
    private static String items(Map<String,Long> items){
        var result=new StringJoiner("   ·   ");
        items.forEach((key,value)->result.add(num(value)+" × "+label(key)));
        return result.toString();
    }
    private void refresh(){
        var tool=detect();
        if(manualRank>=0)rank=manualRank;
        if(manualTier>=0)tier=manualTier;
        boolean online=minecraft.player!=null&&minecraft.level!=null;
        var stock=!online?Map.<String,Long>of():inventoryOnly?CraftingTracker.inventory:CraftingTracker.owned;
        String title=rank<0?"Prestige inconnu":rank==10?"Prestige 10 atteint":"Prestige "+rank+" → "+(rank+1);
        String pick=tier<0?"Pioche inconnue":planner.tiers().get(tier);
        model=WebUi.page("prestigeplan",title,pick);
        model.addProperty("rank",rank);model.addProperty("tier",tier);
        model.addProperty("rankAuto",manualRank<0);model.addProperty("tierAuto",manualTier<0);
        model.addProperty("tab",tab);model.addProperty("inventoryOnly",inventoryOnly);
        String note=!online?"Hors ligne · simulation sans stock":inventoryOnly?"Inventaire uniquement":
            "Inventaire + stockages mémorisés + ajouts · "+(CraftingTracker.profile().storage.containsKey("ender")?"Ender Chest mémorisé":"ouvrez /ec pour actualiser");
        if(online&&CraftingTracker.unknownShulkers>0)note+=" · "+CraftingTracker.unknownShulkers+" boîtes non lues";
        model.addProperty("note",note);
        lines.clear();
        var rows=new JsonArray();model.add("rows",rows);
        if(rank==10||rank<0||tier<0){
            String hint=rank==10?"Dernier prestige du wiki atteint. La renaissance est disponible.":
                "Tenez votre pioche et affichez le compteur de prestige, ou utilisez les boutons − et +.";
            model.addProperty("hint",hint);lines.add(hint);return;
        }
        var plan=planner.next(rank,tier,stock);
        model.addProperty("target",plan.target());model.addProperty("coins",num(plan.coins()));
        if(balance>=0)model.addProperty("moneyLeft",num(Math.max(0,plan.coins()-balance)));
        model.addProperty("xp",plan.xp());model.addProperty("level",online?minecraft.player.experienceLevel:-1);
        if(tab==2){
            for(var step:plan.steps()){
                String cost=num(step.coins())+" $  ·  "+(step==plan.steps().getLast()?"XP ":"Niveau ")+num(step.level());
                boolean active=step==plan.steps().getFirst()&&tier==pick(tool)&&!step.tasks().isEmpty();
                var lore=active?tool.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().stream().map(Component::getString).toList():List.<String>of();
                String tasks=String.join("   ·   ",step.tasks());
                var live=kiru.swing.ObjectiveLines.select(lore).stream().skip(1).map(lore::get).map(PrestigePlan::progress).toList();
                String progress=live.isEmpty()?"":String.join("   ·   ",live);
                rows.add(WebUi.object("name",step.title(),"cost",cost,"items",items(step.items()),"tasks",tasks,"progress",progress));
                lines.add(step.title()+"   "+cost);
                for(String part:List.of(items(step.items()),tasks,progress))if(!part.isEmpty())lines.add(part);
            }
        }else{
            for(var row:plan.rows()){
                if(tab!=3&&(tab==0)!=row.raw())continue;
                String id=row.id();
                long inv=online?CraftingTracker.inventory.getOrDefault(id,0L):0;
                long stored=online&&!inventoryOnly?CraftingTracker.stored.getOrDefault(id,0L):0;
                long extra=Math.max(0,stock.getOrDefault(id,0L)-inv-stored);
                rows.add(WebUi.object("name",label(id),"required",num(row.required()),"used",num(row.owned()),
                    "missing",num(row.missing()),"done",row.missing()==0,"bag",num(inv),"stored",num(stored),"extra",num(extra)));
                lines.add(label(id)+(tab==3?"   Sac "+inv+"   Stock "+stored+"   Ajout "+extra:
                    "   "+num(row.owned())+" / "+num(row.required())+"   Reste "+num(row.missing())));
            }
        }
        if(rows.isEmpty())lines.add("Aucun besoin supplémentaire.");
        lines.add("Pioche "+plan.target()+"   "+num(plan.coins())+" $   "+plan.xp()+" XP");
        lines.add(note);
    }
    @Override public void tick(){if(++ticks%10==0)refresh();}
    private int capacity(){return Math.max(1,(h-108)/12);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        UiTheme.screen(g,x,y,w,h);
        g.text(font,model.get("title").getAsString()+"   ·   "+model.get("subtitle").getAsString(),x+10,y+33,UiTheme.TEXT,false);
        offset=Math.min(offset,Math.max(0,lines.size()-1));
        for(int i=0;i<capacity()&&i+offset<lines.size();i++)
            g.text(font,font.plainSubstrByWidth(lines.get(i+offset),w-20),x+10,y+76+i*12,UiTheme.TEXT,false);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
