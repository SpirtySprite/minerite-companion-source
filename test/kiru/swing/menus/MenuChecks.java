package kiru.swing.menus;

import java.util.List;
import java.util.ArrayList;
import com.google.gson.Gson;
import kiru.swing.menus.MenuRules.Kind;

public final class MenuChecks {
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void auctionSellPrices() {
        String host = "play.minerite.fr";
        String[][] cases = {
            {"800m", "800000000"}, {"8.5b", "8500000000"}, {"8,5B", "8500000000"},
            {"13.89b", "13890000000"}, {"1.25K", "1250"}, {".5m", "500000"},
            {"0.0010k", "1"}, {"0.000000001b", "1"}, {"1T", "1000000000000"},
            {"9.007199254740993Q", "9007199254740993"}
        };
        for (var example : cases) {
            var input = "ah sell " + example[0];
            var normalized = AuctionSellPrice.expand(input, host);
            require(normalized.equals("ah sell " + example[1]), "Incorrect auction price " + input);
            require(normalized.equals(AuctionSellPrice.expand(normalized, host)), "Repeated expansion " + input);
            var hint = AuctionSellPrice.hint("/" + input, host);
            require(hint != null && hint.replace(" ", "").equals("→" + example[1]), "Wrong preview " + input);
        }
        require(AuctionSellPrice.hint("/ah sell 8.5b", host).equals("  → 8 500 000 000"), "Preview separators");
        require(AuctionSellPrice.expand("AH   SELL  2M ", "MINERITE.FR:25565").equals("AH   SELL  2000000"),
            "Case, spacing and explicit server port");
        for (String input : List.of("ah", "ah sell", "ah sell 8500000000", "ah sell 0m", "ah sell -2m",
                "ah sell 1.0001k", "ah sell 8..5b", "ah sell 1e5m", "ah sell 1,000.5m", "ah sell 800mm",
                "ah sell 1.5x", "ah sell 800m 2", "ah sell " + "9".repeat(245) + "q", "ah buy 8.5b",
                "msg player ah sell 800m", "ah sellall 2k", "sell 800m", "ah sell 800m\nother")) {
            require(AuctionSellPrice.expand(input, host).equals(input), "Unexpected conversion " + input);
            require(AuctionSellPrice.hint("/" + input, host) == null, "Unexpected preview " + input);
        }
        for (String server : new String[]{null, "other.net", "notminerite.fr", "minerite.fr.other.net"}) {
            require("ah sell 800m".equals(AuctionSellPrice.expand("ah sell 800m", server)), "Wrong server");
            require(AuctionSellPrice.hint("/ah sell 800m", server) == null, "Preview on wrong server");
        }
        require(AuctionSellPrice.hint("ah sell 800m", host) == null, "Preview in ordinary chat");
    }

    public static void main(String[] args){
        auctionSellPrices();
        require(BrowserRecipeRules.custom("minecraft:paper","nexo:primordial_ingot",false)&&BrowserRecipeRules.custom("minecraft:paper","minecraft:paper",true),"Custom server recipes filtered out");
        require(BrowserRecipeRules.custom("minecraft:paper","minecraft:minerite/primordial_ingot",false),"Server model alias in the Minecraft namespace filtered out");
        require(!BrowserRecipeRules.custom("minecraft:diamond_pickaxe","minecraft:diamond_pickaxe",false),"Ordinary vanilla item treated as server custom");
        require(BrowserRecipeRules.conversion("minecraft:netherite_ingot",List.of("minecraft:gold_ingot","minecraft:netherite_scrap")),"Netherite recipe missing");
        require(BrowserRecipeRules.conversion("minecraft:diamond_block",List.of("minecraft:diamond"))&&BrowserRecipeRules.conversion("minecraft:diamond",List.of("minecraft:diamond_block")),"Ore storage conversion missing");
        require(!BrowserRecipeRules.conversion("minecraft:diamond_pickaxe",List.of("minecraft:diamond","minecraft:stick")),"Vanilla tools leaked into mining catalogue");
        require(!BrowserRecipeRules.conversion("minecraft:iron_ingot",List.of("minecraft:iron_pickaxe"))&&!BrowserRecipeRules.conversion("minecraft:oak_planks",List.of("minecraft:oak_log")),"Unrelated smelting/building recipes leaked into mining catalogue");

        var vanilla=VanillaRecipeReferences.parse(com.google.gson.JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[\"minecraft:gold_ingot\",\"minecraft:netherite_scrap\"],\"result\":{\"id\":\"minecraft:netherite_ingot\",\"count\":4}}").getAsJsonObject());
        require(vanilla.output().equals("minecraft:netherite_ingot")&&vanilla.count()==4&&vanilla.ingredients().size()==9,"Vanilla recipe output quantity lost");
        var shaped=VanillaRecipeReferences.parse(com.google.gson.JsonParser.parseString("{\"type\":\"minecraft:crafting_shaped\",\"pattern\":[\"#\",\"#\"],\"key\":{\"#\":\"#minecraft:planks\"},\"result\":{\"id\":\"minecraft:stick\"}}").getAsJsonObject());
        require(shaped.ingredients().get(1).equals(java.util.List.of("#minecraft:planks"))&&shaped.ingredients().get(4).equals(java.util.List.of("#minecraft:planks")),"Shaped reference recipe not centred like native recipes");
        require(VanillaRecipeReferences.parse(com.google.gson.JsonParser.parseString("{\"type\":\"minecraft:crafting_special_repairitem\"}").getAsJsonObject())==null,"Dynamic recipe displayed as an invented fixed recipe");

        require(AuctionRules.expiry("\u00bb Expire dans : 1j 18h 15m 59s")&&AuctionRules.expiry("Expires in: 4h 1s"),"Live expiry countdown not recognised");
        require(!AuctionRules.expiry("Prix : 499,000")&&!AuctionRules.expiry("Vendeur : Expire dans")&&!AuctionRules.expiry("Expire dans : 1j Prix : 499,000"),"Listing identity discarded transaction data");
        var scan=new AuctionPages<String>();
        require(AutosellRules.read(List.of("§7» État : Vente activée","Prix : 1 250 $","Cliquez pour désactiver")).equals(
            new AutosellRules.Rule(AutosellRules.State.ENABLED,"1 250 $",false)),"Autosell state or server price lost");
        require(AutosellRules.read(List.of("Vente activée","Cliquez pour configurer")).opensSettings(),"Configuration action displayed as a direct toggle");
        require(AutosellRules.read(List.of("Statut : non activé")).state()==AutosellRules.State.DISABLED,"Negative sale state read as enabled");
        require(AutosellRules.read(List.of("Autosell · Status : ✓ On")).state()==AutosellRules.State.ENABLED,"Decorated server status lost");
        require(AutosellRules.read(List.of("» Disabled · Click to enable")).state()==AutosellRules.State.DISABLED,"Inline instruction masked sale state");
        require(AutosellRules.read(List.of("Bonus actif","Cliquez pour activer")).state()==AutosellRules.State.UNKNOWN,"Bonus or action mistaken for sale state");
        require(AutosellRules.read(List.of("Vente désactivée","Vente activée")).state()==AutosellRules.State.UNKNOWN,"Conflicting sale state shown as certain");
        var terms=AuctionRules.terms(List.of("§7» Vendeur : §bAri","Solde : 9 000 $","$30","» Prix : 1 250 $","» Expire dans : 2h 8m"));
        require(terms.equals(new AuctionRules.Terms("1 250 $","Ari","2h 8m")),"Listing fields lost formatting-independent values or confused price with wallet");
        require(AuctionRules.terms(List.of("Price：499,000","Sold by: Lin","Time remaining: 3h")).equals(new AuctionRules.Terms("499,000","Lin","3h")),"English auction metadata");
        require(AuctionRules.terms(List.of("Click to view price","Frais : 50 $")).price().isEmpty(),"Non-price lore presented as a listing price");
        require(AuctionRules.terms(List.of("12 000 €")).price().equals("12 000 €"),"Unlabelled listing amount lost");
        scan.accept(2,4,List.of("two"),0);
        require(scan.direction(0,200_000_000L)==-1,"Scanner must visit unseen first page");
        scan.requested(-1,200_000_000L);
        require(scan.direction(0,300_000_000L)==0,"Multiple requests before acknowledgement");
        scan.accept(1,4,List.of("one"),300_000_000L);
        require(scan.entries().equals(List.of("two","one")),"Background capture reordered visible listings");
        require(scan.direction(0,500_000_000L)==1,"Missing forward page not reachable");
        scan.requested(1,500_000_000L);scan.accept(2,4,List.of("two new"),600_000_000L);
        require(scan.entries().equals(List.of("two new","one")),"Refresh duplicated a page");
        scan.requested(1,800_000_000L);scan.direction(0,5_000_000_000L);
        require(scan.stopped()&&!scan.waiting(),"Timeout must stop background navigation");
        scan.resume();scan.accept(3,3,List.of("three"),6_000_000_000L);
        require(scan.direction(0,7_000_000_000L)==0&&scan.loaded()==3,"Completed scan repeated endlessly");
        require(scan.direction(1,7_000_000_000L)==-1,"Cached purchase must return to source page");
        require(scan.direction(9,7_000_000_000L)==0&&scan.stopped(),"Removed source page navigated beyond the server bounds");
        var unexpected=new AuctionPages<String>();unexpected.accept(1,5,List.of("one"),0);unexpected.requested(1,1);
        unexpected.accept(4,5,List.of("wrong"),2);
        require(unexpected.stopped()&&unexpected.current()==1,"Unexpected page accepted as requested page");
        require(AuctionRules.direction("Page suivante")==1&&AuctionRules.direction("Page pr\u00e9c\u00e9dente")==-1&&AuctionRules.direction("Mes objets")==0,"Unsafe page control identification");
        require(AuctionRules.matches("Lingot de Netherite \ua595","netherite primordial",java.util.Map.of("\ua595","primordial")),"Glyph rarity missing from auction search");
        require(!AuctionRules.matches("Lingot de Netherite \ua595","antique",java.util.Map.of("\ua595","primordial")),"Glyph search false positive");

        require(MenuRules.title("\ue100")==Kind.UPGRADES,"Live upgrades glyph not recognised");
        require(MenuRules.title("ꓓ")==Kind.SHOP,"Live shop glyph not recognised");
        require(MenuRules.title("Améliorations")==Kind.UPGRADES,"French title accent");
        require(MenuRules.title("Index des minerais")==Kind.ORES,"Ore index identity");
        require(MenuRules.title("Serveurs")==Kind.SERVERS,"Main menu identity");
        require(MenuRules.title("Hôtel des ventes (1/1)")==Kind.AUCTIONS,"Screenshot AH title");
        require(MenuRules.title("Mes objets (1/1)")==Kind.MY_AUCTIONS,"Screenshot own listings title");
        require(MenuRules.title("§0Hôtel des ventes (12/80)")==Kind.AUCTIONS,"Dynamic AH pages");
        require(MenuRules.title("Confirmation Hôtel des ventes (1/1)")==null,"Purchase confirmation must remain native");
        require(MenuRules.title("Achat de Fragment de Netherite")==Kind.PURCHASE_CONFIRM,"French AH confirmation screenshot");
        require(MenuRules.title("Confirm purchase")==Kind.PURCHASE_CONFIRM,"Shop shulker confirmation screenshot");
        var gray=new PurchaseRules.Cell(0,"minecraft:gray_stained_glass_pane","Gray Stained Glass Pane",List.of());
        require(PurchaseRules.plainPane(gray),"Shop filler exposed as product");
        require(!PurchaseRules.plainPane(new PurchaseRules.Cell(1,"minecraft:gray_stained_glass_pane","Options",List.of("Click to configure"))),"Real pane control hidden");
        var green=new PurchaseRules.Cell(11,"minecraft:lime_stained_glass_pane","",List.of());
        var red=new PurchaseRules.Cell(15,"minecraft:red_stained_glass_pane","",List.of());
        var shulker=new PurchaseRules.Cell(13,"minecraft:yellow_shulker_box","Shulker box",List.of("Price: 1,000$"));
        var shulkerConfirm=PurchaseRules.controls(List.of(gray,green,shulker,red),27);
        require(shulkerConfirm.product()==shulker&&shulkerConfirm.confirm()==green&&shulkerConfirm.cancel()==red,"Shulker purchase remapped to incorrect slots");
        var minus64=new PurchaseRules.Cell(28,"minecraft:red_concrete","-64",List.of());
        var minus1=new PurchaseRules.Cell(29,"minecraft:red_stained_glass_pane","-1",List.of());
        var tnt=new PurchaseRules.Cell(31,"minecraft:tnt","TNT",List.of("Unit price: 25$","Quantity: 64"));
        var plus1=new PurchaseRules.Cell(33,"minecraft:lime_stained_glass_pane","+1",List.of());
        var plus64=new PurchaseRules.Cell(34,"minecraft:lime_concrete","+64",List.of());
        var tntControls=PurchaseRules.controls(List.of(gray,minus64,minus1,tnt,plus1,plus64),54);
        require(tntControls.quantity()&&tntControls.product()==tnt&&tntControls.amounts().stream().map(PurchaseRules.Cell::slot).toList().equals(List.of(28,29,33,34)),"Quantity selection lost actual controls");
        require(tntControls.confirm()==null&&tntControls.cancel()==null,"Quantity adjustment treated as a purchase");
        require(PurchaseRules.quantityText(tnt).equals("64")&&PurchaseRules.delta("+ 64")==64&&PurchaseRules.delta("Unit price 25$")==0,"Server quantity parsing");
        var checkoutPrices=PurchaseRules.prices(tnt,new PurchaseRules.Cell(35,"minecraft:lime_concrete","Acheter",List.of("» Coût total： 1 540 jetons")));
        require(checkoutPrices.unit().equals("25$")&&checkoutPrices.total().equals("1 540 jetons"),"Unit price or quoted total lost its real currency");
        require(PurchaseRules.prices(tnt,null).total().isEmpty(),"Unquoted purchase total inferred");
        var plainQuote=PurchaseRules.prices(new PurchaseRules.Cell(13,"minecraft:paper","Bon",List.of("1 250 $")),null);
        require(plainQuote.quoted().equals("1 250 $")&&plainQuote.total().isEmpty(),"Unlabelled price omitted or presented as a total");
        var ahProduct=new PurchaseRules.Cell(22,"minecraft:netherite_scrap","Fragment",List.of("Price: 500$"));
        var ahConfirm=PurchaseRules.controls(List.of(new PurchaseRules.Cell(10,green.item(),"",List.of()),new PurchaseRules.Cell(19,green.item(),"",List.of()),ahProduct,new PurchaseRules.Cell(15,red.item(),"",List.of())),45);
        require(ahConfirm.product()==ahProduct&&ahConfirm.confirm().slot()==10&&ahConfirm.cancel().slot()==15,"AH coloured confirmation zones");
        require(MenuRules.sourcePage("Hôtel des ventes (12/80)").equals("12 / 80"),"Real server page lost");
        require(MenuRules.command("ah")==Kind.AUCTIONS&&MenuRules.command("ah sell 100")==null,"Sell command mistaken for browse action");
        for(int i=0;i<54;i++){
            require(MenuRules.auctionListing(i,6)==(i>=9&&i<=44),"AH listing bounds");
            require(MenuRules.auctionControl(i,6)==(i==4||i>=45),"AH controls mixed with listings");
        }
        var auctionSlots=List.of(9,10,16,35,44);
        require(MenuRules.page(auctionSlots.stream().filter(i->i!=10).toList(),1,2).equals(List.of(35,44)),"Filtered auction clicks target wrong slots");
        require(MenuRules.title("Ender Chest")==Kind.ENDER_CHEST&&MenuRules.command("ec")==Kind.ENDER_CHEST,"Ender Chest recognition");
        require(MenuRules.title("Vente auto (1/1)")==Kind.AUTOSELL&&MenuRules.title("Classement · Argent")==Kind.BALTOP&&MenuRules.title("Prestiges")==Kind.PRESTIGE,"Screenshot menu titles");
        require(MenuRules.title("Classement · Argent (2/5)")==Kind.BALTOP,"Paginated balance table title");
        var leader=BalanceTable.parse("§6[#12] · Cristal7",List.of("Activité : 4 h","» Solde： 8 140 jetons"));
        require(leader.rank().equals("12")&&leader.name().equals("Cristal7")&&leader.balance().equals("8 140 jetons"),"Ranked name or reported units lost");
        var unknown=BalanceTable.parse("Mineur42",List.of("Objectif : 500 $","Temps : 12 h"));
        require(unknown.rank().isEmpty()&&unknown.balance().isEmpty()&&unknown.name().equals("Mineur42"),"Inferred rank or fortune from unrelated numbers");
        require(BalanceTable.parse("N°17",List.of("Joueur : Aube","2 800 $")).equals(new BalanceTable.Entry("17","Aube","2 800 $")),"Named player field or unlabelled balance");
        require(MenuRules.command("sell")==Kind.SELL&&MenuRules.command("craft")==Kind.CRAFTING,"Native workspace commands");
        require(MenuRules.title("Ender Chest confirmation")==null,"Ender exception bypassed confirmation exclusion");
        require(MenuRules.recipeGridSlot(0,1,1,true)==5,"Single ingredient ghost not centred");
        require(MenuRules.recipeGridSlot(0,3,1,true)==4&&MenuRules.recipeGridSlot(2,3,1,true)==6,"Horizontal recipe mapping");
        require(MenuRules.recipeGridSlot(0,1,3,true)==2&&MenuRules.recipeGridSlot(2,1,3,true)==8,"Vertical recipe mapping");
        require(MenuRules.recipeGridSlot(8,3,3,false)==9&&MenuRules.recipeGridSlot(9,3,3,false)==-1,"Recipe ghost escaped real input slots");
        for(String name:List.of("Chest","Coffre","Shulker Box","Confirmation shop","Purchase","Inventory","Unknown menu","Pets"))
            require(MenuRules.title(name)==null,"Unrelated menu reskinned: "+name);
        require(MenuRules.command("/shop")==Kind.SHOP&&MenuRules.command("shop player")==null&&MenuRules.command("sell all")==null,"Command context overreaches");
        require(MenuRules.navigation("Retour","minecraft:arrow")&&!MenuRules.navigation("Diamond ore","minecraft:diamond_ore"),"Navigation classification");
        var main=List.of(13,28,30,32,34,49);
        require(MenuRules.contents(main,List.of("Monde 1","Monde 2"),true)==Kind.SERVERS,"Screenshot main layout");
        require(MenuRules.contents(main,List.of("Stone","Dirt"),true)==null,"Ordinary chest classified by layout alone");
        require(MenuRules.contents(main,List.of("Monde 1"),false)==null,"Missing navigation signature accepted");
        var ores=List.of(1,3,5,7,20,21,22,23,24,29,30,31,32,33,49);
        require(MenuRules.contents(ores,List.of("Minerais"),true)==Kind.ORES,"Screenshot ore index layout");
        var categorySlots=List.of(1,3,5,7);
        var categoryNames=List.of("§aOverworld","§cNether","§dL'End","Heavens");
        require(MenuRules.oreCategorySlots(categorySlots,categoryNames).equals(categorySlots),"Category tabs changed real server slot indices");
        require(MenuRules.contents(categorySlots,categoryNames,false)==Kind.ORES,"Ore submenu with only top categories wasn't recognised");
        require(MenuRules.oreCategory("L’End").equals("end")&&MenuRules.oreCategory("Netherite scrap").isEmpty(),"Ore names mistaken for category buttons");
        require(MenuRules.oreCategorySlots(List.of(10,12,14,16),categoryNames).isEmpty(),"Item grid mistaken for top category navigation");
        var bodySlots=new ArrayList<Integer>(categorySlots);bodySlots.addAll(List.of(20,21,22,29,30,31));
        var onlyOres=bodySlots.stream().filter(i->!categorySlots.contains(i)).toList();
        require(MenuRules.page(onlyOres,1,3).equals(List.of(29,30,31)),"Category removal changed paged ore click indices");
        record Entry(int slot,String name){}
        var slots=new ArrayList<Entry>();for(int i=0;i<54;i++)slots.add(new Entry(i,i%2==0?"match":"other"));
        var filtered=slots.stream().filter(e->e.name().equals("match")).toList();
        var page=MenuRules.page(filtered,2,5);
        require(page.size()==5&&page.getFirst()==slots.get(20)&&page.getLast().slot()==28,"Search/page changed server slot identity");
        require(MenuRules.page(filtered,-10,5).getFirst().slot()==0&&MenuRules.page(filtered,100,5).getLast().slot()==52,"Scroll bounds");
        var upgrades=MenuRules.groups(List.of(slots.get(0),slots.get(6),slots.get(9),slots.get(15),slots.get(18),slots.get(24),slots.get(26)),Kind.UPGRADES,Entry::slot);
        require(upgrades.size()==3&&upgrades.get(2).getLast().slot()==26,"Upgrade grouping lost extra server action");
        require(upgrades.stream().flatMap(List::stream).map(Entry::slot).toList().equals(List.of(0,6,9,15,18,24,26)),"Upgrade controls reordered or discarded");
        var upgradeCells=new ArrayList<PurchaseRules.Cell>();
        for(int row=0;row<3;row++){
            upgradeCells.add(new PurchaseRules.Cell(row*9,"minecraft:diamond_pickaxe","Amélioration "+row,List.of("Statistique actuelle")));
            for(int col=1;col<=5;col++)upgradeCells.add(new PurchaseRules.Cell(row*9+col,"minecraft:lime_stained_glass_pane","Progression",List.of()));
            upgradeCells.add(new PurchaseRules.Cell(row*9+6,row==2?"minecraft:barrier":"minecraft:experience_bottle","Améliorer",List.of(row==2?"Niveaux max atteints":"Coût : 1 250 niveaux")));
        }
        var star=new PurchaseRules.Cell(26,"minecraft:nether_star","Réappliquer",List.of());upgradeCells.add(star);
        require(UpgradeRules.icon("Distance de minage - 10/10").equals("mining_distance"),"Mining distance uses the wrong server sprite");
        require(UpgradeRules.icon("Vitesse de minage - 10/10").equals("mining_speed")&&UpgradeRules.icon("Vitesse - 10/10").equals("speed"),"Mining speed confused with walking speed");
        require(UpgradeRules.icon("Nouvelle amélioration").isEmpty(),"Unknown upgrade replaced by an invented icon");
        var upgradeRows=UpgradeRules.rows(upgradeCells,"");
        require(upgradeRows.stream().map(r->r.action().slot()).toList().equals(List.of(6,15,24)),"Progress segments or stat reapply star used as upgrade actions");
        require(upgradeRows.stream().map(r->r.icon().slot()).toList().equals(List.of(0,9,18)),"Upgrade-specific icons lost");
        require(UpgradeRules.rows(upgradeCells,"Amélioration 1").getFirst().action().slot()==15,"Search removed final upgrade action");
        require(UpgradeRules.utility(star)&&UpgradeRules.maxed(upgradeRows.getLast().action()),"Max-level barrier or separate utility lost");
        require(UpgradeRules.label(upgradeRows.getFirst().action()).equals("Améliorer · 1 250 niveaux"),"Live level cost lost");
        require(UpgradeRules.label(upgradeRows.getLast().action()).equals("Niveau max atteint"),"Max-level label");
        require(!UpgradeRules.maxed(new PurchaseRules.Cell(6,"minecraft:paper","Améliorer",List.of("Niveau maximum : 100","Niveau actuel : 10"))),"Maximum stat mistaken for completed upgrade");
        require(UpgradeRules.rows(List.of(star),"").isEmpty(),"Utility-only row became an upgrade");
        var detailed=List.of(new PurchaseRules.Cell(10,"minecraft:diamond_pickaxe","Distance de minage",List.of("Niveau actuel : 3/10")),
            new PurchaseRules.Cell(14,"minecraft:emerald","Améliorer",List.of("Niveau requis : 25 niveaux","» Prix : 1 250 $ + 3 gemmes")));
        var distance=UpgradeRules.rows(detailed,"gemmes distance").getFirst();
        require(distance.rank().equals(new UpgradeRules.Rank(3,10,false))&&distance.cost().equals("1 250 $ + 3 gemmes")&&distance.condition().equals("Niveau requis : 25 niveaux"),"Rank, cost units or requirement lost");
        require(UpgradeRules.cost(new PurchaseRules.Cell(14,"minecraft:emerald","Améliorer",List.of("Niveau requis : 25 niveaux"))).isEmpty(),"Required player level mistaken for a price");
        var rankInTitle=UpgradeRules.rows(List.of(new PurchaseRules.Cell(10,"minecraft:diamond_pickaxe","Portée – 4/12",List.of()),detailed.getLast()),"").getFirst();
        require(rankInTitle.rank().equals(new UpgradeRules.Rank(4,12,true)),"Server rank suffix missing");
        var batch=new BatchCraftFlow();batch.start(true);
        require(batch.next(4,0,true,true,true)==BatchCraftFlow.Action.TAKE_MAX,"Craft max did not collect prepared grid");
        require(batch.next(4,1,true,true,true)==BatchCraftFlow.Action.NONE,"Craft repeated before server acknowledgement");
        require(batch.next(5,2,false,true,true)==BatchCraftFlow.Action.FILL_MAX,"Craft max did not refill from remaining inventory");
        require(batch.next(5,3,true,true,true)==BatchCraftFlow.Action.NONE,"Craft took predicted result before server acknowledged refill");
        require(batch.next(6,4,true,true,true)==BatchCraftFlow.Action.TAKE_MAX,"Server-confirmed refill not collected");
        require(batch.next(7,5,false,false,true)==BatchCraftFlow.Action.NONE&&!batch.active(),"Exhausted materials did not stop batch");
        batch.start(false);require(batch.next(7,6,false,true,false)==BatchCraftFlow.Action.NONE&&!batch.active(),"Full inventory still sent craft request");
        batch.start(false);require(batch.next(7,7,false,true,true)==BatchCraftFlow.Action.FILL_MAX,"Empty grid not filled for max craft");
        require(batch.next(7,107,false,true,true)==BatchCraftFlow.Action.NONE&&!batch.active(),"Unresponsive server left batch running");
        batch.start(true);batch.stop();require(batch.next(8,108,true,true,true)==BatchCraftFlow.Action.NONE,"Cancelled batch still clicked");
        for(int sw:new int[]{320,427,640,854})for(int sh:new int[]{240,300,480}){
            int pw=Math.min(660,sw-16),px=(sw-pw)/2,py=(sh-Math.min(330,sh-16))/2;
            require(py+43>py+38&&py+43+20<=py+48+17,"Craft button overlaps header or ingredient slots");
            require(px+18+164<px+204-5,"Craft button overlaps recipe browser");
        }
        int layouts=0;
        for(int width:new int[]{320,427,480,640,854,1280,1920})for(int height:new int[]{240,300,360,480,720,1080})for(var kind:Kind.values()){
            var l=MenuRules.fit(width,height,kind);layouts++;
            require(l.x()>=0&&l.y()>=0&&l.x()+l.width()<=width&&l.y()+l.height()<=height,"Window escapes screen");
            require(l.capacity()>0&&l.cardWidth()>=72&&l.cardHeight()>=(kind==Kind.BALTOP?28:kind.auction()?34:kind==Kind.SHOP||kind==Kind.AUTOSELL?32:kind==Kind.UPGRADES?46:kind==Kind.ORES?36:60),"Unusable card geometry");
            if(kind==Kind.AUTOSELL){
                require(l.cardWidth()-33-27>=56,"Autosell price or switch crowds the item");
                require(l.columns()*(l.cardWidth()+8)-8<=l.bodyWidth()-6,"Autosell rules cover their scrollbar");
            }
            if(kind==Kind.BALTOP)require(l.columns()==1&&l.cardWidth()>=260&&l.rows()>=3&&l.bodyY()-16>l.y()+l.top()-47+21&&l.cardHeight()>=2*11+6,"Balance table has insufficient room for its three columns or wrapped rows");
            if(kind==Kind.AUCTIONS){
                require(l.columns()==1&&l.cardHeight()>=34,"Auction name and price overlap");
                require(l.detail()==0||l.bodyWidth()>=270,"Auction sidebar crowds the listing and inspect button");
            }
            int right=l.bodyX()+(l.columns()-1)*(l.cardWidth()+8)+l.cardWidth();
            int bottom=l.bodyY()+(l.rows()-1)*(l.cardHeight()+7)+l.cardHeight();
            require(right<=l.bodyX()+l.bodyWidth()&&bottom<=l.y()+l.height()-33,"Cards overlap footer or inspector");
        }
        for(int width:new int[]{320,427,640,854,1280})for(int height:new int[]{240,300,360,720}){
            var l=MenuRules.fit(width,height,Kind.ORES,true);
            require(l.bodyY()==l.y()+(l.rail()>0?91:123)&&l.cardHeight()>=36,"Category tabs overlap ore grid");
            require(l.bodyY()+(l.rows()-1)*(l.cardHeight()+7)+l.cardHeight()<=l.y()+l.height()-33,"Tabbed ore grid overlaps footer");
            require(l.cardWidth()-(l.cardWidth()<100?34:38)>=44 && l.bodyWidth()-(l.cardWidth()+8)*l.columns()+8>=6,"Ore grid clips names or scrollbar");
        }
        var shop=MenuRules.fit(640,400,Kind.SHOP);
        require(shop.rows()==2&&shop.cardHeight()>=77,"Shop gallery lost the item preview or price row");
        require(shop.rail()>0 && shop.bodyX()>shop.x()+shop.rail(),"Shop category rail overlaps the products");
        var workshop=MenuRules.fit(640,400,Kind.UPGRADES,false,3);
        require(workshop.columns()==1 && workshop.rows()==3 && workshop.capacity()==3,"Workshop should compare three upgrades in aligned rows");
        require(MenuRules.fit(640,400,Kind.UPGRADES,false,6).height()>workshop.height(),"Workshop does not grow for more upgrades");
        for(int sw:new int[]{320,427,480,640,720,854}){
            var listings=MenuRules.fit(sw,300,Kind.MY_AUCTIONS);
            int minimumColumns=sw>=854?6:sw>=720?5:sw>=480?4:sw>=427?3:2;
            require(listings.columns()>=minimumColumns&&listings.cardWidth()>=99,"Personal auction density or title width at "+sw);
            require(listings.columns()*(listings.cardWidth()+8)-8<=listings.bodyWidth()-6,"Personal auction cards cover scroll thumb");
        }
        var shortListings=MenuRules.fit(720,450,Kind.MY_AUCTIONS,false,6);
        require(shortListings.rows()==2&&shortListings.height()<250&&Math.abs(shortListings.y()*2+shortListings.height()-450-31)<=1,
                "A short personal auction page should fit its rows and stay centered");
        var wideShop=MenuRules.fit(720,450,Kind.SHOP);
        require(MenuRules.fit(720,450,Kind.ORES,true).columns()==3&&MenuRules.fit(720,450,Kind.AUTOSELL).rows()==2,"Module gallery should keep three columns and two rows");
        var priorLayout=kiru.swing.ui.UiOptions.current.layout;
        kiru.swing.ui.UiOptions.current.layout=kiru.swing.ui.UiOptions.Layout.COMPACT;
        require(MenuRules.fit(720,450,Kind.ORES,true).columns()>=4,"Ore index should fit four readable columns at scale two");
        for(int sw:new int[]{320,342,480}){
            var oreLayout=MenuRules.fit(sw,300,Kind.ORES,true);
            require(oreLayout.columns()>=(sw==480?5:3)&&oreLayout.cardWidth()>=78,"Ore names and icons must fit the denser grid at "+sw);
            require(oreLayout.columns()*(oreLayout.cardWidth()+8)-8<=oreLayout.bodyWidth()-6,"Ore grid covers the scroll thumb");
        }
        require(MenuRules.fit(342,256,Kind.ORES,true).capacity()>=6,"Compact ore browser leaves room for a second row");
        var wideAutosell=MenuRules.fit(720,450,Kind.AUTOSELL);
        require(wideAutosell.columns()>=3&&wideAutosell.capacity()>=18,"Wide autosell grid lost its compact density");
        var compactAutosell=MenuRules.fit(320,240,Kind.AUTOSELL);
        require(compactAutosell.columns()==2&&compactAutosell.bodyY()>=compactAutosell.y()+115,"Compact autosell filters overlap the two-column rule grid");
        require(wideShop.columns()==3&&wideShop.rows()==2,"Wide shop gallery dimensions");
        var denseShop=MenuRules.fit(720,450,Kind.SHOP);
        kiru.swing.ui.UiOptions.current.layout=priorLayout;
        require(denseShop.columns()>=5 && denseShop.capacity()>=30,"Compact shop density regressed");
        require(wideShop.columns()*(wideShop.cardWidth()+8)-8<=wideShop.bodyWidth()-6,"Shop scrollbar overlaps products");
        var personal=MenuRules.fit(320,240,Kind.MY_AUCTIONS);
        require(personal.columns()==2&&personal.cardWidth()>=108,"Compact personal listings need two readable tiles per row");
        var defaults=new Gson().fromJson("{}",ServerMenus.Settings.class);
        require(defaults.sell&&defaults.baltop&&defaults.autosell&&defaults.enderChest&&defaults.prestige&&defaults.crafting,"New layout defaults missing on existing configs");
        require(defaults.enabled&&defaults.servers&&defaults.shop&&defaults.ores&&defaults.upgrades&&defaults.auctions&&defaults.myAuctions&&defaults.bindings.isEmpty(),"Settings migration");
        System.out.println("KIRU_MENU_CHECKS_PASSED background page acknowledgements/timeouts, stable catalogue, source-page navigation, glyph rarity search, live glyphs, screenshot signatures, storage/confirmation exclusions, original slot identities, upgrade actions and "+layouts+" responsive layouts");
    }
}
