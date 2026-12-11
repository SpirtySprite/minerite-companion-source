package kiru.swing.clicker;

public final class ClickerBalanceChecks {
    public static void main(String[] arguments){
        content();permanentScaling();gates();packEconomy();legacyRetention();resetPremiumRewards();
        System.out.println("KIRU_CLICKER_BALANCE_CHECKS_PASSED progression gates, logarithmic permanent bonuses, pack reward ceilings, independent prices and retained saves");
    }
    private static void resetPremiumRewards(){
        var state=new ClickerState();state.totalCoins=1e100;
        var game=new ClickerGame(state);
        for(int index=0;index<24;index++)game.click(index*500L);
        require(state.gems>0,"Lifetime earnings prevent fresh-run gem rewards");
        state.prestigeCount=3;state.stars=ClickerLegacy.requiredStars(state);state.totalStars=state.stars;
        require(ClickerLegacy.reset(state),"Heritage fixture did not reset");
        game=new ClickerGame(state);
        for(int index=0;index<24;index++)game.click(index*500L);
        require(state.gems>0,"Heritage reset stalls premium progression");
    }
    private static void content(){
        require(ClickerCatalog.UPGRADES.size()==24&&ClickerCatalog.RESEARCH.size()==18&&ClickerPacks.CARDS.size()==24,"Progression catalog incomplete");
        require(ClickerPacks.MAX_COPIES==640,"Collection ends before late milestones");
        for(var zone:ClickerCatalog.ZONES)require(zone.reward()/zone.health()<=.55,"Zone creates excessive damage-to-money conversion");
    }
    private static void permanentScaling(){
        var state=new ClickerState();state.totalStars=200000;
        var game=new ClickerGame(state);
        require(game.starMultiplier()>1&&game.starMultiplier()<4,"Legacy star balance still creates exponential acceleration");
        require(game.rewardPerBlock()/ClickerCatalog.zone("quarry").reward()<2,"Stars multiply both production and rewards without a bound");
        state.runCoins=1e17;
        require(game.prestigeReward()>0&&game.prestigeReward()<50,"One run creates hundreds of thousands of permanent stars");
        state.totalStars=ClickerGame.LIMIT;state.runCoins=ClickerGame.LIMIT;
        require(game.starMultiplier()<60&&game.prestigeReward()<=1000,"Extreme legacy balance bypasses scaling guard");
    }
    private static void gates(){
        var state=new ClickerState();state.coins=state.gems=state.essence=state.stars=1e25;state.blocks=1e9;
        var game=new ClickerGame(state);
        require(!game.machineUnlocked("cart")&&!game.buy("cart",1),"Second workshop skipped first crew milestone");
        state.machines.put("apprentice",5);
        require(game.machineUnlocked("cart")&&game.buy("cart",5),"Crew milestone does not open next workshop");
        require(game.zoneAvailable("copper")&&game.unlockZone("copper"),"First region cannot open after its crew goal");
        require(!game.upgradeUnlocked("reinforced_drills"),"Specialist upgrade skipped workshop goal");
        state.machines.put("drill",5);
        require(game.upgradeUnlocked("reinforced_drills")&&game.buy("reinforced_drills",1),"Specialist upgrade cannot be purchased");
        state.research.put("fracture",1);
        require(!game.researchUnlocked("thermal")&&!game.research("thermal"),"Nether research appears before Nether exploration");
        require(!game.upgradeUnlocked("constellation")&&!game.buy("constellation",1),"Astral upgrade bought before ascension");
        state.prestigeCount=1;
        require(game.upgradeUnlocked("constellation")&&game.buy("constellation",1),"Ascension fails to open permanent upgrades");
    }
    private static void packEconomy(){
        var state=new ClickerState();state.blocks=1e120;
        ClickerPacks.awardClicker(state);
        int packs=ClickerPacks.packCount(state,"prospection");
        require(packs>0&&packs<400,"Passive damage floods the collection with thousands of packs");
        ClickerPacks.awardClicker(state);
        require(packs==ClickerPacks.packCount(state,"prospection"),"Pack milestone paid twice");
        state.totalClicks=100;ClickerPacks.awardClicker(state);
        require(ClickerPacks.packCount(state,"prospection")==packs+1,"Active manual play did not earn its guaranteed pack");
        state.packs.clear();state.unlockedZones.add("crystal");state.coins=state.gems=1e10;
        double other=ClickerPacks.cost(state,"crystal"),before=ClickerPacks.cost(state,"prospection");
        require(ClickerPacks.open(state,"prospection").size()==3,"Paid pack failed");
        require(ClickerPacks.cost(state,"prospection")>before&&ClickerPacks.cost(state,"crystal")==other,"Pack pricing punishes switching families");
        int purchases=state.packPurchases.get("prospection");state.packs.put("prospection",1);
        ClickerPacks.open(state,"prospection");
        require(state.packPurchases.get("prospection")==purchases,"Earned reward increased paid pack price");
        state.packs.clear();state.packPurchases.put("prospection",10000);state.coins=ClickerGame.LIMIT;
        require(!ClickerPacks.affordable(state,"prospection")&&ClickerPacks.open(state,"prospection").isEmpty(),"Saturated displayed pack price became affordable");
    }
    private static void legacyRetention(){
        var state=new ClickerState();state.coins=1e17;state.stars=state.totalStars=200000;
        state.cards.put("ancient_debris",55);state.machines.put("core",1);state.packs.put("prospection",10000);
        var game=new ClickerGame(state);
        require(state.coins==1e17&&state.stars==200000&&state.cards.get("ancient_debris")==55&&state.packs.get("prospection")==10000,"Balancing erased existing progress");
        require(game.passiveDamage()>0&&state.machines.get("core")==1,"Existing workshop stopped producing due to a new gate");
        require(ClickerPacks.level(state,"ancient_debris")==6&&ClickerPacks.nextMilestone(state,"ancient_debris")==80,"Existing collection has no new long-term milestone");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
