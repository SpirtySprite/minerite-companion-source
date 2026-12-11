package kiru.swing.menus;

import kiru.swing.ui.ListScroll;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class BalanceTable {
    record Entry(String rank,String name,String balance){}
    private record Player(String name,int slot){}
    record Row(Slot slot,ItemStack displayed,Entry entry){
        private Player player(){return new Player(entry.name(),slot.index);}
    }
    private record Place(ListScroll.Position scroll,Player first,Player focused){}
    private static final Pattern PREFIX=Pattern.compile("^(?:\\[?(?:#|[Nn]°)\\s*(\\d+)\\]?|([0-9]+)[.)])(?:\\s*[-:·»|]\\s*|\\s+|$)(.*)$");
    private static final Pattern FIELD=Pattern.compile("^[^\\p{L}\\p{N}]*([\\p{L} ]+?)\\s*[:：]\\s*(.+)$");
    private static final Pattern MONEY=Pattern.compile("(?:[$€]\\s*[0-9][0-9.,\\s\\u202f\\u00a0]*|[0-9][0-9.,\\s\\u202f\\u00a0]*\\s*[$€])");
    private List<Row> rows=List.of();
    private String query="";
    private Player focus;
    private Place beforeSearch;

    static Entry parse(String title,List<String> lore){
        String rank="",name=title,balance="";
        var prefix=PREFIX.matcher(title.replaceAll("§.","").strip());
        if(prefix.matches()){
            rank=prefix.group(1)!=null?prefix.group(1):prefix.group(2);
            name=prefix.group(3).isBlank()?title:prefix.group(3).strip();
        }
        String rawAmount="";
        for(var line:lore){
            var clean=line.replaceAll("§.","").strip();
            var field=FIELD.matcher(clean);
            if(!field.matches()){
                if(rawAmount.isEmpty()&&MONEY.matcher(clean).matches())rawAmount=clean;
                continue;
            }
            String value=field.group(2).strip();
            switch(MenuRules.normalize(field.group(1))){
                case "joueur","pseudo","player","username" -> name=value;
                case "rang","position","rank","place","classement" -> {
                    if(value.matches("#?[0-9]+"))rank=value.replace("#","");
                }
                case "solde","argent","fortune","balance","money","wealth" -> {if(balance.isEmpty())balance=value;}
            }
        }
        return new Entry(rank,name,balance.isEmpty()?rawAmount:balance);
    }
    Row atSlot(int slot){for(var row:rows)if(row.slot().index==slot)return row;return null;}
    List<Row> rows(){return rows;}
    int focused(){return index(focus);}
    void focus(int index){focus=rows.get(index).player();}
    private int index(Player player){
        if(player==null)return -1;
        int match=-1,matches=0;
        for(int i=0;i<rows.size();i++){
            var row=rows.get(i);
            if(!row.entry().name().equals(player.name()))continue;
            if(row.slot().index==player.slot())return i;
            match=i;matches++;
        }
        return matches==1?match:-1;
    }
    ListScroll.Position update(List<Slot> slots,String nextQuery,ListScroll.Position pos){
        boolean searching=!query.equals(nextQuery);
        if(!searching&&slots.size()==rows.size()){
            boolean same=true;
            for(int i=0;i<slots.size();i++)if(slots.get(i)!=rows.get(i).slot()||!ItemStack.matches(rows.get(i).displayed(),slots.get(i).getItem())){same=false;break;}
            if(same)return null;
        }
        Player first=rows.isEmpty()?null:rows.get(Math.min(pos.firstItem(),rows.size()-1)).player();
        Place old=new Place(pos,first,focus),restore=null;
        if(searching){
            if(query.isEmpty())beforeSearch=old;
            if(nextQuery.isEmpty()){restore=beforeSearch;beforeSearch=null;}
            focus=null;
        }else if(!rows.isEmpty())restore=old;
        query=nextQuery;
        var next=new ArrayList<Row>(slots.size());
        for(var slot:slots){
            Row prior=atSlot(slot.index);
            var stack=slot.getItem();
            if(prior!=null&&ItemStack.matches(prior.displayed(),stack))next.add(prior);
            else next.add(new Row(slot,stack.copy(),parse(stack.getHoverName().getString(),
                stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().stream().map(Component::getString).toList())));
        }
        rows=next;
        if(restore==null)return null;
        int anchor=index(restore.first());
        focus=restore.focused();
        int selected=focused();
        focus=selected<0?null:rows.get(selected).player();
        // A price-only refresh must let an in-flight wheel animation finish.
        if(!searching&&(anchor<0||anchor==pos.firstItem()))return null;
        var saved=restore.scroll();
        return new ListScroll.Position(anchor<0?saved.firstItem():anchor,saved.rowFraction(),saved.atEnd());
    }
}
