package kiru.swing.clicker;

import java.util.Random;

public final class ClickerAdventureChecks {
    public static void main(String[] args){contracts();routes();artifacts();challenges();layers();malformed();randomized();System.out.println("CLICKER_ADVENTURE_CHECKS_PASSED contracts, route banking, equipment, trial rules, four reset layers, corruption recovery and 10000 mixed actions");}
    private static void contracts(){
        var game=new ClickerGame(new ClickerState());var s=game.state();
        check(ClickerAdventure.action(s,"contractStart","clicks"),"Contract start");
        check(!ClickerAdventure.action(s,"contractStart","blocks"),"Active contract replaced");
        check(!ClickerAdventure.action(s,"contractClaim",""),"Premature claim");
        for(int i=0;i<60;i++)game.click(i*500L);
        check(ClickerAdventure.action(s,"contractClaim",""),"Contract claim");
        check(s.adventure.shards==10&&s.adventure.contracts==1&&s.adventure.rations==4,"Contract reward");
        check(!ClickerAdventure.action(s,"contractClaim",""),"Contract duplicate reward");
        check(ClickerAdventure.action(s,"contractStart","recruits"),"Recruit contract");
        s.coins=100000;game.buy("apprentice",3);s.totalClicks+=20;
        check(ClickerAdventure.action(s,"contractClaim",""),"Cumulative recruits progress");
    }
    private static void routes(){
        var s=new ClickerGame(new ClickerState()).state();s.adventure.contracts=1;
        check(ClickerAdventure.action(s,"routeStart",""),"Route start");
        check(!ClickerAdventure.action(s,"routeBank",""),"Empty route bank");
        for(int i=0;i<6;i++)check(ClickerAdventure.action(s,"routeChoice","safe"),"Safe route choice");
        check(!s.adventure.routeActive&&s.adventure.expeditions==1&&s.adventure.seals==1&&s.adventure.shards==45,"Complete route rewards");
        check(!ClickerAdventure.action(s,"routeBank",""),"Duplicate bank");
        check(ClickerAdventure.action(s,"routeStart",""),"Second route");
        ClickerAdventure.action(s,"routeChoice","safe");check(ClickerAdventure.action(s,"routeBank",""),"Early bank");
        check(s.adventure.shards==50&&s.adventure.seals==1,"Early bank rewards");
        s.adventure.rations=0;check(!ClickerAdventure.action(s,"routeStart",""),"Free route entry");
        boolean incident=false;
        for(int seed=1;seed<=100&&!incident;seed++){
            var candidate=new ClickerGame(new ClickerState()).state();candidate.adventure.contracts=1;candidate.adventure.seed=seed;
            ClickerAdventure.action(candidate,"routeStart","");ClickerAdventure.action(candidate,"routeChoice","ruin");
            if(!candidate.adventure.routeActive){incident=true;check(candidate.adventure.routeIncident&&candidate.adventure.shards==22,"Hazard rescue payout");}
        }
        check(incident,"Hazard route never failed");
    }
    private static void artifacts(){
        var game=new ClickerGame(new ClickerState());var s=game.state();s.adventure.shards=10000;
        double base=game.clickDamage();
        for(var artifact:ClickerAdventure.ARTIFACTS)check(ClickerAdventure.action(s,"artifactCraft",artifact.id()),"Craft");
        check(ClickerAdventure.action(s,"artifactEquip","hammer"),"Equip hammer");
        check(game.clickDamage()>base,"Equipment effect");
        check(ClickerAdventure.action(s,"artifactEquip","clock"),"Equip clock");
        check(!ClickerAdventure.action(s,"artifactEquip","heart"),"Equip beyond slots");
        check(ClickerAdventure.action(s,"artifactEquip","hammer"),"Unequip");check(ClickerAdventure.action(s,"artifactEquip","heart"),"Replacement equipment");
        check(ClickerAdventure.action(s,"ritual",""),"Ritual");
        for(int i=0;i<50;i++)game.click(i*500L);check(s.adventure.boostHits==0,"Ritual did not expire");
        s.adventure.shards=0;check(!ClickerAdventure.action(s,"artifactCraft","hammer"),"Free craft");
    }
    private static void challenges(){
        var game=new ClickerGame(new ClickerState());var s=game.state();s.prestigeCount=1;s.machines.put("apprentice",50);
        check(ClickerAdventure.action(s,"challengeStart","manual"),"Challenge start");
        check(s.machines.isEmpty()&&game.passiveDamage()==0&&!game.buy("apprentice",1),"Manual trial rules");
        s.runCoins=ClickerGame.PRESTIGE_THRESHOLD;check(!game.prestige(),"Prestige during challenge");
        for(int i=0;i<60;i++)game.click(i*500L);
        check(ClickerAdventure.action(s,"challengeClaim",""),"Challenge completion");
        check(s.adventure.seals==2&&s.adventure.challenge.isEmpty(),"Trial reward");
        check(!ClickerAdventure.action(s,"challengeClaim",""),"Duplicate challenge reward");
        s.totalStars=1000;check(ClickerAdventure.action(s,"challengeStart","muted"),"Muted trial");
        check(game.starMultiplier()==1&&!game.activate("overdrive",1),"Muted trial rules");
        check(ClickerAdventure.action(s,"challengeCancel",""),"Cancel challenge");check(game.starMultiplier()>1,"Trial restriction retained");
        ClickerAdventure.action(s,"challengeStart","dense");check(game.nodeMaxHealth()==40&&s.nodeHealth==40,"Dense trial health");
        ClickerAdventure.action(s,"challengeCancel","");check(game.nodeMaxHealth()==20&&s.nodeHealth==20,"Dense trial cleanup");
    }
    private static void layers(){
        var game=new ClickerGame(new ClickerState());var s=game.state();var a=s.adventure;
        s.research.put("legacy_resets",3);s.research.put("legacy_force",1);s.research.put("legacy_crowns",5);s.research.put("legacy_total",5);a.seals=30;a.challenges.put("manual",1);s.cards.put("ancient_debris",3);a.artifacts.put("hammer",2);
        check(!ClickerAdventure.action(s,"rebirth",""),"Unconfirmed reset");check(ClickerAdventure.action(s,"rebirth","confirm"),"Renaissance reset");
        check(a.rebirths==1&&a.cores==2&&!s.research.containsKey("legacy_force")&&s.cards.get("ancient_debris")==3&&a.artifacts.get("hammer")==2,"Renaissance retention");
        check(!ClickerAdventure.action(s,"rebirth","confirm"),"Duplicate Renaissance");
        check(ClickerAdventure.action(s,"talentBuy","core_edge"),"Core talent");
        check(!ClickerAdventure.action(s,"talentBuy","core_edge"),"Duplicate talent");
        a.rebirths=3;for(String id:ClickerAdventure.CHALLENGES)a.challenges.put(id,1);a.seals=20;
        check(ClickerAdventure.action(s,"singularity","confirm"),"Singularity");check(a.singularities==1&&a.darkStars==1&&!a.talents.containsKey("core_edge"),"Singularity lower layer reset");
        check(ClickerAdventure.action(s,"talentBuy","cosmic_horizon"),"Cosmic talent");check(ClickerAdventure.maxDepth(s)==10,"Cosmic route depth");
        check(!ClickerAdventure.action(s,"singularity","confirm"),"Duplicate Singularity");
    }
    private static void malformed(){
        var s=new ClickerState();s.adventure=null;new ClickerGame(s);check(s.adventure!=null,"Old-save migration");
        var a=s.adventure;a.talents=null;a.artifacts=null;a.equipped=null;a.challenges=null;a.profession=null;a.contract=null;a.challenge=null;a.shards=-10;a.routeDepth=Integer.MAX_VALUE;a.contractStart=Double.NaN;
        new ClickerGame(s);check(a.shards==0&&a.contractStart==0&&a.equipped.isEmpty(),"Malformed adventure state");
    }
    private static void randomized(){
        var game=new ClickerGame(new ClickerState());var s=game.state();var random=new Random(75123);s.prestigeCount=1;s.adventure.shards=10000;s.adventure.contracts=1;s.adventure.rations=100;
        for(int i=0;i<10000;i++){
            switch(random.nextInt(9)){
                case 0->game.click(i*500L);case 1->game.advance(.25);case 2->ClickerAdventure.action(s,"contractStart",ClickerAdventure.CONTRACTS.get(random.nextInt(3)));case 3->ClickerAdventure.action(s,"contractClaim","");case 4->ClickerAdventure.action(s,"routeStart","");case 5->ClickerAdventure.action(s,"routeChoice",ListHolder.ROUTES.get(random.nextInt(3)));case 6->ClickerAdventure.action(s,"routeBank","");case 7->ClickerAdventure.action(s,"artifactCraft",ClickerAdventure.ARTIFACTS.get(random.nextInt(6)).id());default->ClickerAdventure.action(s,"artifactEquip",ClickerAdventure.ARTIFACTS.get(random.nextInt(6)).id());
            }
            check(s.adventure.shards>=0&&s.adventure.seals>=0&&s.adventure.rations>=0&&s.adventure.equipped.size()<=ClickerAdventure.slots(s),"Randomized bounds");
        }
    }
    private static final class ListHolder {private static final java.util.List<String> ROUTES=java.util.List.of("safe","vein","ruin");}
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
