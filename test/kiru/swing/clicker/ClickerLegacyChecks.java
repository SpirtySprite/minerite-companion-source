package kiru.swing.clicker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ClickerLegacyChecks {
    public static void main(String[] arguments){
        var state=new ClickerState();
        var before=snapshot(state);
        require(!ClickerLegacy.reset(state)&&before.equals(snapshot(state)),"Premature reset changed state");
        state.prestigeCount=3;
        state.stars=24;
        before=snapshot(state);
        require(!ClickerLegacy.reset(state)&&before.equals(snapshot(state)),"Missing stars accepted");
        state.stars=100;
        state.totalStars=150;
        state.totalCoins=123456789;
        state.blocks=1200;
        state.gems=12;
        state.essence=13;
        state.runCoins=200000000;
        state.machines.put("apprentice",20);
        state.upgrades.put("edge",10);
        state.research.put("survey",1);
        state.relics.add("kept");
        state.claimedMissions.add("kept");
        state.unlockedZones.add("nether");
        state.zone="nether";
        require(ClickerLegacy.reward(state)==2,"Reward scaling incorrect");
        require(ClickerLegacy.reset(state),"Ready reset rejected");
        require(ClickerLegacy.crowns(state)==2&&ClickerLegacy.resets(state)==1,"Crowns not awarded");
        require(state.coins==50&&state.gems==0&&state.essence==0&&state.stars==0&&state.runCoins==0,"Reset currency rules incorrect");
        require(state.machines.isEmpty()&&state.upgrades.isEmpty()&&!state.research.containsKey("survey"),"Reset retained ordinary production");
        require(state.totalStars==150&&state.totalCoins==123456789&&state.blocks==1200,"Lifetime statistics erased");
        require(state.relics.contains("kept")&&state.claimedMissions.contains("kept"),"Persistent collection erased");
        require(state.zone.equals("quarry")&&state.unlockedZones.equals(Set.of("quarry")),"Reset failed to return to quarry");
        require(ClickerLegacy.ascensionsRemaining(state)==3,"New cycle permits immediate reset");
        state.stars=100;
        before=snapshot(state);
        require(!ClickerLegacy.reset(state)&&before.equals(snapshot(state)),"Second reset accepted without new ascensions");
        require(ClickerLegacy.buy(state,"legacy_force"),"Root purchase rejected");
        require(ClickerLegacy.crowns(state)==1&&ClickerLegacy.factor(state,"click")==1.35,"Branch effect or cost incorrect");
        before=snapshot(state);
        require(!ClickerLegacy.buy(state,"legacy_force")&&!ClickerLegacy.buy(state,"legacy_impact")&&!ClickerLegacy.buy(state,"missing")&&before.equals(snapshot(state)),"Invalid purchase changed state");
        state.prestigeCount=6;
        state.stars=640;
        require(ClickerLegacy.reward(state)==4&&ClickerLegacy.reset(state),"Second cycle reward incorrect");
        require(ClickerLegacy.owned(state,"legacy_force")&&ClickerLegacy.crowns(state)==5,"Rebirth erased branch progression");
        require(ClickerLegacy.buy(state,"legacy_impact"),"Unlocked child purchase rejected");
        require(Math.abs(ClickerLegacy.factor(state,"click")-2.7)<1e-9,"Branch multipliers incorrect");
        require(ClickerLegacy.multiplier(state)==2.2,"Lifetime crown bonus incorrect");
        var invalid=new ClickerState();
        invalid.research.put("legacy_crowns",Integer.MAX_VALUE);
        invalid.research.put("legacy_total",5);
        invalid.research.put("legacy_resets",-1);
        invalid.research.put("legacy_prestiges",100);
        invalid.research.put("legacy_impact",1);
        ClickerLegacy.sanitize(invalid);
        require(ClickerLegacy.crowns(invalid)==5&&ClickerLegacy.resets(invalid)==0&&!ClickerLegacy.owned(invalid,"legacy_impact")&&ClickerLegacy.ascensionsRemaining(invalid)==3,"Malformed legacy state survived");
        invalid.stars=Double.POSITIVE_INFINITY;
        invalid.prestigeCount=3;
        require(!ClickerLegacy.ready(invalid),"Infinite reset input accepted");
        require(!ClickerLegacy.ready(null)&&ClickerLegacy.reward(null)==0&&!ClickerLegacy.buy(null,"legacy_force"),"Null state accepted");
        integration();
        System.out.println("KIRU_CLICKER_LEGACY_CHECKS_PASSED reset eligibility, atomic failures, reward scaling, retention, branch prerequisites and malformed counters");
    }
    private static void integration(){
        var state=new ClickerState();
        state.research.put("legacy_crowns",0);
        state.research.put("legacy_total",6);
        state.research.put("legacy_resets",2);
        state.research.put("legacy_prestiges",6);
        state.research.put("legacy_force",1);
        state.research.put("legacy_impact",1);
        state.prestigeCount=7;
        state.cards.put("ancient_debris",3);
        state.cards.put("copper_pick",3);
        state.blocks=100;
        var game=new ClickerGame(state);
        require(ClickerLegacy.crowns(state)==0&&ClickerLegacy.resets(state)==2&&ClickerLegacy.ascensionsRemaining(state)==2,"Sanitizer changed legacy counters");
        require(ClickerLegacy.owned(state,"legacy_force")&&ClickerLegacy.owned(state,"legacy_impact"),"Sanitizer erased branch nodes");
        require(game.metric("research")==0,"Legacy bookkeeping completed research objectives");
        require(Math.abs(game.multiplier()-2.464)<1e-9,"Legacy and all-card multipliers not integrated");
        require(Math.abs(game.clickDamage()-2*2.464*1.16*2.7)<1e-9,"Card and branch click bonuses not integrated");
        ClickerPacks.awardClicker(state);
        int packs=ClickerPacks.packCount(state,"prospection");
        require(packs==1,"Clicker pack milestone missing");
        state.runCoins=ClickerGame.PRESTIGE_THRESHOLD;
        require(game.prestige(),"Integration prestige failed");
        ClickerPacks.awardClicker(state);
        require(ClickerPacks.packCount(state,"prospection")==packs,"Prestige replayed lifetime pack milestone");
        game.sanitize();
        require(ClickerLegacy.crowns(state)==0&&ClickerLegacy.resets(state)==2&&ClickerLegacy.owned(state,"legacy_impact"),"Prestige and reload lost crowns or branches");
        require(ClickerPacks.count(state,"ancient_debris")==3&&ClickerPacks.level(state,"ancient_debris")==2,"Prestige and reload lost card copies");
    }
    private static Map<String,Object> snapshot(ClickerState state){
        var result=new HashMap<String,Object>();
        try{
            for(var field:ClickerState.class.getFields()){
                Object value=field.get(state);
                if(value instanceof Map<?,?> map)value=new HashMap<>(map);
                if(value instanceof Set<?> set)value=new HashSet<>(set);
                result.put(field.getName(),value);
            }
        }catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
        return result;
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
