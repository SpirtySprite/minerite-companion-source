package kiru.swing.stats;

import com.google.gson.Gson;
import java.math.BigDecimal;
import java.util.Map;

public final class StatsChecks {
    public static void main(String[] args) {
        payout("+1 894,00 \uA447", "1894.00");
        payout("+250 XP | +1 894,00 \uA419", "1894.00");
        payout("+2.75m$", "2750000");
        payout("+1,234.56 coins", "1234.56");
        payout("+1.234,56$", "1234.56");
        payout("+1,234$", "1234");
        payout("+25,5k argent", "25500");
        payout("+2\u202f750,25 \uA491", "2750.25");
        require(PayoutParser.parse("+250 XP").isEmpty(), "XP counted as money");
        require(PayoutParser.parse("+250 XP | Balance: 1,000 coins").isEmpty(), "XP with nearby balance counted as money");
        require(PayoutParser.parse("Balance 2.75m$").isEmpty(), "Balance counted as payout");
        require(PayoutParser.parse("-100$").isEmpty(), "Spending counted as income");
        require(PayoutParser.parse("+250").isEmpty(), "Unidentified number counted as money");
        require(SessionBook.gains(Map.of("fragment", 64L), Map.of("fragment", 64L)).isEmpty(), "Moving items counted twice");
        require(SessionBook.gains(Map.of("fragment", 64L), Map.of("fragment", 70L)).equals(Map.of("fragment", 6L)), "Gain amount wrong");
        require(SessionBook.gains(Map.of("fragment", 64L), Map.of("fragment", 1L)).isEmpty(), "Removed items counted as drops");
        for(String colour:new String[]{"","white_","orange_","magenta_","light_blue_","yellow_","lime_","pink_","gray_","light_gray_","cyan_","purple_","blue_","brown_","green_","red_","black_"}){
            require(MiningDropRules.excluded("minecraft:"+colour+"shulker_box","minecraft:"+colour+"shulker_box"),"A shulker colour was counted as a reward");
        }
        require(MiningDropRules.excluded("minecraft:netherite_pickaxe","minecraft:netherite_pickaxe"),"Vanilla pickaxe pickup was not excluded");
        require(MiningDropRules.excluded("minecraft:paper","nexo:legendaire_pickaxe"),"Custom pickaxe pickup was not excluded");
        require(MiningDropRules.excluded("minecraft:shears","cisailles_anim:cisaille_ultime"),"Cisaille pickup was not excluded");
        require(MiningDropRules.excluded("minecraft:paper","kiru_library:imports/dragon-mecha-overlord"),"Studio pickaxe pickup was not excluded");
        require(!MiningDropRules.excluded("minecraft:netherite_scrap","nexo:ultime_fragment")&&!MiningDropRules.excluded("minecraft:paper","nexo:mythique_fragment"),"Real fragment rewards were excluded");
        require(!MiningDropRules.excluded("minecraft:shulker_shell","minecraft:shulker_shell"),"Shulker shell was mistaken for a container");
        var cleanup=new SessionBook();var dirty=cleanup.start("minerite",100);dirty.earnings=new BigDecimal("250");dirty.elapsedMillis=500;
        var box=new SessionBook.Drop("minecraft:blue_shulker_box","","Box");box.count=1;dirty.drops.put("box",box);
        var tool=new SessionBook.Drop("minecraft:paper","nexo:commun_pickaxe","Pickaxe");tool.count=1;dirty.drops.put("tool",tool);
        var fragment=new SessionBook.Drop("minecraft:paper","nexo:legendaire_fragment","Fragment");fragment.count=12;dirty.drops.put("fragment",fragment);
        cleanup.finish(200,"saved");cleanup.start("minerite",300).drops.put("tool",tool);cleanup.removeNonDrops();
        require(cleanup.active.drops.isEmpty()&&cleanup.history.getFirst().totalDrops()==12&&cleanup.history.getFirst().earnings.compareTo(new BigDecimal("250"))==0&&cleanup.history.getFirst().elapsedMillis==500,"Recap cleanup lost real rewards, money or elapsed time");
        var rates=new SessionBook().start("minerite",100);rates.observedBlocks=100;
        DropRates.record(rates,new SessionBook.Drop("minecraft:paper","nexo:legendaire_fragment","Fragment"),4,Map.of());
        DropRates.record(rates,new SessionBook.Drop("minecraft:paper","nexo:ultime_fragment","Fragment"),12,Map.of());
        rates.observedBlocks=150;require(DropRates.percentage(rates,rates.rarityDrops.get("Legendary"))==25&&DropRates.since(rates,rates.rarityDrops.get("Legendary"))==50,"Observed rarity share/drought incorrect");
        DropRates.record(rates,new SessionBook.Drop("minecraft:paper","nexo:legendaire_ingot","Lingot"),64,Map.of());require(rates.rarityDrops.get("Legendary").units==4,"Crafted ingot counted as fragment drop");
        var oldSession=new Gson().fromJson("{}",SessionBook.Session.class);require(!oldSession.ratesTracked&&oldSession.rarityDrops.isEmpty(),"Old history fabricated drop data");
        var rateCopy=new Gson().fromJson(new Gson().toJson(rates),SessionBook.Session.class);require(rateCopy.observedBlocks==150&&rateCopy.rarityDrops.get("Ultimate").units==12,"Rarity session history lost on save");
        var book = new SessionBook();
        var session = book.start("minerite", 100);
        var drop = new SessionBook.Drop("minecraft:amethyst_shard", "nexo:fragment", "Fragment");
        drop.count = 17;
        session.drops.put("fragment", drop);
        session.earnings = new BigDecimal("1234567890.12");
        session.elapsedMillis = 55000;
        book.finish(200, "Saved manually");
        require(book.active == null && book.history.size() == 1 && book.history.getFirst().totalDrops() == 17, "Saving session lost data");
        book.start("another server", 300);
        require(book.active.totalDrops() == 0 && book.active.earnings.signum() == 0, "New session was not reset");
        var gson = new Gson();
        var restored = gson.fromJson(gson.toJson(book), SessionBook.class);
        require(restored.history.getFirst().earnings.compareTo(new BigDecimal("1234567890.12")) == 0, "Money precision lost");
        require(restored.history.getFirst().elapsedMillis == 55000 && restored.history.getFirst().totalDrops() == 17, "History did not round-trip");
        for (int index = 0; index < 250; index++) { book.start("test", index); book.finish(index, "test"); }
        require(book.history.size() == 200, "History size not bounded");
        var deltas=new InventoryDeltaTracker();require(deltas.sample(Map.of("ore",64L),true).isEmpty(),"First inventory snapshot counted as drops");
        require(deltas.sample(Map.of("ore",66L),true).get("ore")==2,"Normal mining gains were lost");
        deltas.sample(Map.of("ore",2L),false);require(deltas.sample(Map.of("ore",66L),true).isEmpty(),"Returning a cursor stack after closing inventory counted as a mining drop");
        require(deltas.sample(Map.of("ore",67L),true).get("ore")==1,"Mining did not resume after menu closure");
        deltas.reset();require(deltas.sample(Map.of("ore",99L),true).isEmpty(),"Reconnecting counted an inventory as new drops");
        deltas.reset();require(!deltas.ready(),"Idle tracker retained a stale baseline");deltas.baseline(Map.of("ore",99L));require(deltas.ready()&&deltas.sample(Map.of("ore",100L),true).get("ore")==1,"First reward after idle mining was lost");
        var broken=new Gson().fromJson("{\"active\":{\"server\":null,\"earnings\":null,\"elapsedMillis\":-1,\"drops\":null,\"rarityDrops\":null},\"history\":[null,{\"drops\":{\"missing\":null,\"bad\":{\"item\":null},\"real\":{\"item\":\"minecraft:gold_ingot\",\"name\":null,\"model\":null,\"count\":3}},\"rarityDrops\":{\"broken\":null}}]}",SessionBook.class);
        broken.sanitize();require(broken.active.earnings.signum()==0&&broken.active.elapsedMillis==0&&broken.history.size()==1&&broken.history.getFirst().totalDrops()==3,"Incomplete session history can still crash or lose valid rewards");
        broken.finish(300,"Recovered");require(broken.active==null&&broken.history.size()==2,"Repaired session could not be saved");
        System.out.println("KIRU_STATS_CHECKS_PASSED payouts, menu-transfer exclusion, reconnect baselines and repaired session history");
    }

    private static void payout(String text, String expected) {
        var value = PayoutParser.parse(text).orElseThrow(() -> new IllegalStateException("Payout missed: " + text));
        require(value.compareTo(new BigDecimal(expected)) == 0, "Payout amount wrong: " + text + " -> " + value);
    }
    private static void require(boolean condition, String message) { if (!condition) { throw new IllegalStateException(message); } }
}
