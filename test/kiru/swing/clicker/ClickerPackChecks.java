package kiru.swing.clicker;

import java.util.HashMap;
import java.util.Map;

public final class ClickerPackChecks {
    public static void main(String[] arguments){
        awards();milestones();transactions();collection();sanitation();
        System.out.println("KIRU_CLICKER_PACK_CHECKS_PASSED mining awards, clicker awards, duplicate milestones, costs, collection and sanitation");
    }
    private static void awards(){
        var state=new ClickerState();
        ClickerPacks.awardMining(state,499);require(ClickerPacks.packCount(state,"minerite")==0,"Early mining pack");
        ClickerPacks.awardMining(state,1001);require(ClickerPacks.packCount(state,"minerite")==3&&state.miningPackRemainder==0,"Mining batches lost progress");
        ClickerPacks.awardMining(state,-1);require(state.miningBlocks==1500,"Negative mining progress");
        state.blocks=169;ClickerPacks.awardClicker(state);require(ClickerPacks.packCount(state,"prospection")==1,"Clicker threshold");
        ClickerPacks.awardClicker(state);require(ClickerPacks.packCount(state,"prospection")==1,"Repeated clicker award");
        state.blocks=170;ClickerPacks.awardClicker(state);require(ClickerPacks.packCount(state,"prospection")==2,"Clicker remainder lost");
        ClickerPacks.awardMining(state,Long.MAX_VALUE);require(ClickerPacks.packCount(state,"minerite")==10000&&state.miningBlocks==9000000000000000L,"Huge mining award overflow");
        ClickerPacks.awardMining(state,Long.MAX_VALUE);require(state.miningBlocks==9000000000000000L,"Mining counter overflow");
    }
    private static void milestones(){
        var state=new ClickerState();
        for(int copies=0;copies<=640;copies++){
            state.cards.put("ancient_debris",copies);
            int expected=0;for(int milestone:new int[]{1,3,6,10,20,40,80,160,320,640})if(copies>=milestone)expected++;
            require(ClickerPacks.level(state,"ancient_debris")==expected,"Wrong duplicate milestone");
            require(Math.abs(ClickerPacks.bonus(state,"all")-expected*.06)<1e-10,"Wrong local buff");
            require(ClickerPacks.nextMilestone(state,"ancient_debris")>=copies,"Next milestone regressed");
        }
    }
    private static void transactions(){
        for(var pack:ClickerPacks.PACKS){
            var state=new ClickerState();long seed=state.packSeed;
            require(ClickerPacks.open(state,pack.id()).isEmpty()&&state.packSeed==seed&&state.packsOpened==0,"Unaffordable pack mutated state");
            state.packs.put(pack.id(),1);
            require(ClickerPacks.open(state,pack.id()).size()==3&&state.packs.get(pack.id())==0,"Earned pack not consumed once");
            if(pack.currency().isEmpty())continue;
            state.unlockedZones.add("crystal");state.unlockedZones.add("nether");
            state.coins=ClickerPacks.cost(state,pack.id());state.gems=state.coins;state.essence=state.coins;
            require(ClickerPacks.open(state,pack.id()).size()==3,"Paid pack rejected");
            double balance=switch(pack.currency()){case "coins"->state.coins;case "gems"->state.gems;default->state.essence;};
            require(balance==0,"Incorrect pack cost");
        }
        var state=new ClickerState();state.coins=1e120;require(ClickerPacks.open(state,"invalid").isEmpty()&&state.coins==1e120,"Unknown pack mutation");
    }
    private static void collection(){
        var first=new ClickerState();var second=new ClickerState();
        first.packs.put("minerite",10000);second.packs.put("minerite",10000);
        for(int i=0;i<10000;i++)require(ClickerPacks.open(first,"minerite").equals(ClickerPacks.open(second,"minerite")),"Pack RNG not replayable");
        require(first.cards.size()==ClickerPacks.CARDS.size(),"Collection failed to converge");
        for(var card:ClickerPacks.CARDS)require(ClickerPacks.count(first,card.id())==640,"Capped collection failed to converge");
        double before=first.essence;first.packs.put("minerite",1);
        var draws=ClickerPacks.open(first,"minerite");require(draws.stream().allMatch(ClickerPacks.Draw::converted)&&first.essence==before+3,"Max duplicates not converted");
    }
    private static void sanitation(){
        var state=new ClickerState();state.cards=null;state.packs=new HashMap<>(Map.of("minerite",Integer.MAX_VALUE,"invalid",1));state.packPity=null;
        state.miningBlocks=-1;state.miningPackRemainder=Long.MAX_VALUE;state.packSeed=0;state.clickerPackBlocks=Double.NaN;
        ClickerPacks.sanitize(state);
        require(state.cards!=null&&state.packPity!=null&&state.packs.size()==1&&state.packs.get("minerite")==10000,"Map sanitation");
        require(state.miningBlocks==0&&state.miningPackRemainder==499&&state.packSeed!=0&&state.clickerPackBlocks==0,"Counter sanitation");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
