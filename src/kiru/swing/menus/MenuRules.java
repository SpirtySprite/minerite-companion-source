package kiru.swing.menus;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;


public final class MenuRules {
    private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("\\p{M}"),FORMATTING=java.util.regex.Pattern.compile("§.");
    public enum Kind {
        SERVERS("Servers", "Choose your destination"), SHOP("Shop", "Browse the server catalogue"),
        ORES("Ore index", "Explore ores and rarities"), UPGRADES("Upgrades", "Your pickaxe, further"),
        AUCTIONS("Auction house", "Browse player listings"), MY_AUCTIONS("My items", "Manage your auction listings"),
        SELL("Sell", "Choose what to sell"), BALTOP("Balance leaderboard", "The server's wealthiest players"),
        AUTOSELL("Autosell", "Choose what sells automatically"), ENDER_CHEST("Ender Chest", "Your personal storage"),
        PRESTIGE("Prestige", "Your next milestone"), CRAFTING("Crafting", "Recipes and your crafting grid"),
        PURCHASE_CONFIRM("Confirm purchase", "Review this server purchase"), QUANTITY("Choose quantity", "Choose the amount to buy");
        public final String title, subtitle;
        Kind(String title,String subtitle){this.title=title;this.subtitle=subtitle;}
        public boolean auction(){return this==AUCTIONS||this==MY_AUCTIONS;}
        public boolean library(){return auction()||this==SHOP||this==UPGRADES||this==AUTOSELL||this==PRESTIGE||this==ORES||this==BALTOP;}
        public boolean transaction(){return this==PURCHASE_CONFIRM||this==QUANTITY;}
    }
    public static String normalize(String value){
        return FORMATTING.matcher(MARKS.matcher(Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)).replaceAll("")).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }
    public static boolean storageOrConfirmation(String text){
        String s=normalize(text);
        return s.contains("ender")||s.contains("shulker")||s.contains("coffre")||s.contains("chest")
            ||s.contains("confirm")||s.contains("achat")||s.contains("purchase")||s.contains("inventaire")||s.contains("inventory");
    }
    public static Kind title(String title){
        String clean=normalize(title);
        if(PurchaseRules.confirmationTitle(title))return Kind.PURCHASE_CONFIRM;
        if(clean.matches("(?:ender chest|enderchest|coffre de l'ender|coffre de l’ender)(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?"))return Kind.ENDER_CHEST;
        if(storageOrConfirmation(title))return null;
        if(title.indexOf('\ue100')>=0||title.indexOf('\ua4d2')>=0)return Kind.UPGRADES;
        if(title.indexOf('\ua4d3')>=0||title.indexOf('\ua4d4')>=0)return Kind.SHOP;
        String s=normalize(title);
        if(s.matches("(?:vente auto|vente automatique|autosell|auto sell)(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?"))return Kind.AUTOSELL;
        if(s.matches("(?:sell|vente|vendre|menu de vente)"))return Kind.SELL;
        if(s.equals("prestiges")||s.equals("prestige"))return Kind.PRESTIGE;
        if(s.matches("(?:classement\\s*[·•»|:-]\\s*argent|baltop|balance leaderboard)(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?"))return Kind.BALTOP;
        if(s.equals("crafting")||s.equals("craft")||s.equals("etabli"))return Kind.CRAFTING;
        if(s.matches("(?:hotel des ventes|auction house|auctions)(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?"))return Kind.AUCTIONS;
        if(s.matches("(?:mes objets|my items|my auctions|mes ventes)(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?"))return Kind.MY_AUCTIONS;
        if(s.contains("amelioration")||s.equals("upgrades")||s.equals("pickaxe upgrades"))return Kind.UPGRADES;
        if(s.equals("shop")||s.equals("boutique")||s.equals("server shop"))return Kind.SHOP;
        if(s.contains("index")&&(s.contains("ore")||s.contains("minera")))return Kind.ORES;
        if(s.equals("serveurs")||s.equals("servers")||s.equals("menu principal")||s.equals("main menu"))return Kind.SERVERS;
        return null;
    }
    public static Kind command(String command){
        String s=normalize(command).replaceFirst("^/", "");
        if(s.indexOf(' ')>=0)return null;
        return switch(s){
            case "menu","serveurs","servers","server" -> Kind.SERVERS;
            case "shop","boutique" -> Kind.SHOP;
            case "ores","oreindex","index","minerais" -> Kind.ORES;
            case "upgrade","upgrades","ameliorations","amelioration" -> Kind.UPGRADES;
            case "ah","auction","auctionhouse","hdv" -> Kind.AUCTIONS;
            case "sell","vente","vendre" -> Kind.SELL;
            case "baltop","balancetop" -> Kind.BALTOP;
            case "autosell" -> Kind.AUTOSELL;
            case "prestige","prestiges" -> Kind.PRESTIGE;
            case "ec","enderchest","echest" -> Kind.ENDER_CHEST;
            case "craft","workbench" -> Kind.CRAFTING;
            default -> null;
        };
    }
    public static boolean auctionListing(int slot,int rows){return slot>=9&&slot<(rows-1)*9;}
    public static boolean auctionControl(int slot,int rows){return slot==4||slot>=(rows-1)*9;}
    public static int recipeGridSlot(int ingredient,int width,int height,boolean shaped){
        if(ingredient<0||width<1||width>3||height<1||height>3||ingredient>=width*height)return -1;
        int x=ingredient%width,y=ingredient/width;
        if(shaped){x+=(3-width)/2;y+=(3-height)/2;}
        return 1+y*3+x;
    }
    public static String sourcePage(String title){
        var match=java.util.regex.Pattern.compile("\\((\\d+)\\s*/\\s*(\\d+)\\)\\s*$").matcher(normalize(title));
        return match.find()?match.group(1)+" / "+match.group(2):"";
    }
    public static boolean navigation(String name,String item){
        String s=normalize(name);
        return item.equals("minecraft:barrier")||s.equals("retour")||s.equals("back")||s.equals("fermer")||s.equals("close")
            ||s.startsWith("page suivante")||s.startsWith("page precedente")||s.startsWith("next page")||s.startsWith("previous page");
    }
    public static String oreCategory(String name){
        String text=normalize(name).replace('’','\'');
        if(text.matches(".*\\boverworld\\b.*"))return "overworld";
        if(text.matches(".*\\bnether\\b.*"))return "nether";
        if(text.matches(".*\\b(?:l'|the )?end\\b.*"))return "end";
        if(text.matches(".*\\bheavens?\\b.*"))return "heavens";
        return "";
    }
    public static List<Integer> oreCategorySlots(List<Integer> slots,List<String> names){
        var result=new java.util.LinkedHashMap<String,Integer>();
        for(int i=0;i<Math.min(slots.size(),names.size());i++){
            String category=oreCategory(names.get(i));
            if(slots.get(i)<9&&!category.isEmpty())result.putIfAbsent(category,slots.get(i));
        }
        return List.copyOf(result.values());
    }
    public static Kind contents(List<Integer> slots,List<String> names,boolean barrierAt49){
        if(oreCategorySlots(slots,names).size()==4)return Kind.ORES;
        if(!barrierAt49)return null;
        String words=normalize(String.join(" ",names));
        if(slots.containsAll(List.of(13,28,30,32,34))&&slots.size()<=12
                &&(words.contains("monde")||words.contains("serveur")||words.contains("world")||words.contains("mine")))return Kind.SERVERS;
        if(slots.containsAll(List.of(1,3,5,7,20,21,22,23,24,29,30,31,32,33))&&slots.size()<=22
                &&(words.contains("minera")||words.contains("ore")||words.contains("rarete")||words.contains("netherite")||words.contains("debris")))return Kind.ORES;
        return null;
    }
    public static <T> List<T> page(List<T> entries,int page,int capacity){
        int start=Math.clamp(page,0,Math.max(0,(entries.size()-1)/capacity))*capacity;
        return entries.subList(start,Math.min(entries.size(),start+capacity));
    }
    public static <T> List<List<T>> groups(List<T> entries,Kind kind,java.util.function.ToIntFunction<T> slot){
        var groups=new java.util.LinkedHashMap<Integer,java.util.ArrayList<T>>();
        for(T entry:entries){int index=slot.applyAsInt(entry);groups.computeIfAbsent(kind==Kind.UPGRADES?index/9:index,k->new java.util.ArrayList<>()).add(entry);}
        return groups.values().stream().map(v->(List<T>)List.copyOf(v)).toList();
    }
    public record Layout(int x,int y,int width,int height,int detail,int columns,int rows,int cardWidth,int cardHeight,int categoryHeight,int rail,int top){
        public int bodyX(){return x+16+rail;} public int bodyY(){return y+top+categoryHeight;}
        public int bodyWidth(){return width-32-rail-(detail>0?detail+14:0);}
        public int capacity(){return columns*rows;}
    }
    private static int topMargin(int screenHeight,int h){
        int free=screenHeight-h;
        return free>=37?(free+31)/2:free/2;
    }
    public static Layout fit(int sw,int sh,Kind kind){
        return fit(sw,sh,kind,false);
    }
    public static Layout fit(int sw,int sh,Kind kind,boolean categories){
        return fit(sw,sh,kind,categories,-1);
    }
    public static Layout fit(int sw,int sh,Kind kind,boolean categories,int entryCount){
        int w=Math.min(760,sw-16),h=Math.min(450,sh-16);
        boolean market=kind.library();
        if(market && sw>=520){w=Math.min(632,sw-48);h=Math.min(366,sh-(sh>=320?40:16));}
        if(kind==Kind.ORES)w=Math.min(808,sw-16);
        if(kind==Kind.MY_AUCTIONS||kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.COMPACT){
            if(market&&sw>=520&&kind!=Kind.ORES){w=Math.min(688,sw-48);h=Math.min(404,sh-(sh>=320?40:16));}
        }
        if(kind==Kind.PRESTIGE){
            int rail=w>=540&&h>=270?Math.min(146,w/4):0;
            return new Layout((sw-w)/2,topMargin(sh,h),w,h,0,1,1,w-rail-32,h-130,0,rail,91);
        }
        if(kind==Kind.SHOP){
            boolean compact=kiru.swing.ui.UiOptions.current.layout==kiru.swing.ui.UiOptions.Layout.COMPACT;
            int rail=w>=520&&h>=282?Math.min(135,w/5):0,top=rail>0?62:91;
            int gridWidth=w-32-rail-6; // Leave the scroll thumb outside the product tiles.
            int space=h-top-83;
            boolean gallery=space>=161 && gridWidth>=350 && !compact;
            int cols=Math.clamp((gridWidth+8)/(gallery?125:92),1,gallery?3:6);
            int rowCount=gallery?2:Math.max(1,(space+7)/43);
            int cardHeight=Math.clamp((space-(rowCount-1)*7)/rowCount,32,gallery?128:43);
            return new Layout((sw-w)/2,topMargin(sh,h),w,h,0,cols,rowCount,(gridWidth-(cols-1)*8)/cols,cardHeight,0,rail,top);
        }
        boolean worldRail=categories&&kind==Kind.ORES&&w>=550&&h>=300;
        if((kind==Kind.AUTOSELL||kind==Kind.ORES)&&w>=540&&h>=300
                &&kiru.swing.ui.UiOptions.current.layout!=kiru.swing.ui.UiOptions.Layout.COMPACT){
            w=Math.min(w,632);
            int rail=Math.min(135,w/5),body=w-rail-38;
            int tileHeight=(h-91-43-7)/2;
            return new Layout((sw-w)/2,topMargin(sh,h),w,h,0,3,2,(body-16)/3,tileHeight,0,rail,91);
        }
        int categoryHeight=categories&&kind==Kind.ORES&&!worldRail?32:0;
        var mode=kiru.swing.ui.UiOptions.current.layout;
        boolean inspector=mode!=kiru.swing.ui.UiOptions.Layout.FOCUS && w>=620 && h>=300;
        int detail=inspector?switch(kind){
            case UPGRADES, PRESTIGE, SERVERS, BALTOP, AUTOSELL, MY_AUCTIONS -> 0;
            case SHOP -> 184;
            case ORES -> w>=760?152:136;
            case AUCTIONS -> 194;
            default -> 212;
        }:0;
        int rail=worldRail?Math.clamp((w-480)/2,101,124):market&&kind!=Kind.ORES&&kind!=Kind.MY_AUCTIONS&&w>=470&&h>=270?Math.clamp(w/5,116,146):0;
        if(kind==Kind.AUCTIONS&&w>=530&&h>=280&&mode!=kiru.swing.ui.UiOptions.Layout.FOCUS)detail=Math.min(155,w/4);
        int body=w-32-rail-(detail>0?detail+14:0);
        if(kind==Kind.AUCTIONS&&detail>0&&body<270){
            body+=detail+14;detail=0;
        }
        int columns=switch(kind){
            case UPGRADES -> 1;
            case BALTOP, PRESTIGE, AUCTIONS -> 1;
            case MY_AUCTIONS -> Math.max(1,(body+2)/108);
            case SHOP -> Math.max(1,body/132);
            case SERVERS -> Math.max(1,body/198);
            case ORES -> Math.max(1,(body+2)/86);
            case AUTOSELL -> Math.max(1,(body+2)/124);
            case SELL -> Math.max(1,body/174);
            default -> Math.max(1,body/145);
        };
        if(kind==Kind.UPGRADES && entryCount>=0){
            int bands=Math.max(1,(entryCount+columns-1)/columns);
            h=Math.min(h,134+bands*56);
        }
        int target=switch(kind){
            case SHOP -> 102;
            case AUCTIONS -> 43;
            case MY_AUCTIONS -> 53;
            case ORES -> 47;
            case AUTOSELL -> 43;
            case UPGRADES -> 56;
            case SERVERS -> 96;
            case BALTOP -> 37;
            default -> 76;
        };
        if(mode==kiru.swing.ui.UiOptions.Layout.COMPACT)target-=6;
        int top=kind==Kind.BALTOP&&rail==0?88:kind==Kind.AUCTIONS||kind==Kind.BALTOP?111:kind==Kind.AUTOSELL&&rail==0?117:91;
        int footer=kind==Kind.BALTOP||kind==Kind.ORES?36:43;
        if(kind==Kind.MY_AUCTIONS&&entryCount>=0)
            h=Math.min(h,top+footer+Math.max(1,Math.ceilDiv(entryCount,columns))*target);
        int available=h-top-footer-categoryHeight;
        int rowBudget=available+(kind==Kind.ORES||kind==Kind.BALTOP?7:0);
        int minimum=kind==Kind.BALTOP?28:kind.auction()?34:kind==Kind.AUTOSELL?32:kind==Kind.ORES?36:kind==Kind.UPGRADES?46:categories?48:60;
        target=Math.max(minimum+7,target);
        int rows=Math.max(1,Math.min((int)Math.ceil(available/(double)target),rowBudget/(minimum+7)));
        int ch=Math.max(28,Math.min(target-7,rowBudget/rows-7));
        int gridWidth=kind.auction()||kind==Kind.BALTOP||kind==Kind.AUTOSELL||kind==Kind.ORES||kind==Kind.UPGRADES?body-6:body;
        return new Layout((sw-w)/2,topMargin(sh,h),w,h,detail,columns,rows,(gridWidth-(columns-1)*8)/columns,ch,categoryHeight,rail,top);
    }
}
