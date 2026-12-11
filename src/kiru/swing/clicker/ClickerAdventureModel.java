package kiru.swing.clicker;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import kiru.swing.web.WebUi;

public final class ClickerAdventureModel {
    public static JsonObject create(ClickerGame game){
        var s=game.state();var a=s.adventure;var model=WebUi.object("shards",a.shards,"seals",a.seals,"cores",a.cores,"darkStars",a.darkStars,"rations",a.rations,"contracts",a.contracts,"expeditions",a.expeditions,"deepest",a.deepest,"rebirths",a.rebirths,"singularities",a.singularities,"slots",ClickerAdventure.slots(s),"equipped",a.equipped.size(),"boostHits",a.boostHits,"ritualReady",a.shards>=20&&a.boostHits==0&&!ClickerAdventure.mutedTrial(s));
        var professions=new JsonArray();
        professions.add(WebUi.object("id","miner","name","Tailleur de roche","description","Dégâts au clic +30 %.","selected",a.profession.equals("miner")));
        professions.add(WebUi.object("id","engineer","name","Ingénieur","description","Production des machines +30 %.","selected",a.profession.equals("engineer")));
        professions.add(WebUi.object("id","scout","name","Éclaireur","description","Crédits +20 %. Risque réduit de 10 points en expédition.","selected",a.profession.equals("scout")));
        model.add("professions",professions);model.addProperty("professionLocked",a.routeActive);
        var offers=new JsonArray();
        for(String id:ClickerAdventure.CONTRACTS)offers.add(WebUi.object("id",id,"name",ClickerAdventure.contractName(id),"goal",ClickerAdventure.contractGoal(s,id),"unit",switch(id){case "clicks"->"coups de pioche";case "blocks"->"blocs extraits";default->"recrutements";},"reward",ClickerAdventure.contractReward(s)));
        model.add("offers",offers);
        model.add("contract",WebUi.object("id",a.contract,"name",ClickerAdventure.contractName(a.contract),"progress",ClickerAdventure.contractProgress(s),"goal",a.contractGoal,"manual",ClickerAdventure.manualProgress(s),"ready",ClickerAdventure.contractReady(s),"reward",ClickerAdventure.contractReward(s)));
        var choices=new JsonArray();
        for(String id:java.util.List.of("safe","vein","ruin"))choices.add(WebUi.object("id",id,"name",switch(id){case "safe"->"Galerie balisée";case "vein"->"Veine profonde";default->"Ruines oubliées";},"description",switch(id){case "safe"->"Une progression sûre, avec un butin modeste.";case "vein"->"Un détour plus riche, mais moins stable.";default->"Les plus beaux fragments se cachent dans les passages dangereux.";},"icon",id.equals("safe")?"ore-cavern":id.equals("vein")?"ore-heavens":"ore-end","risk",ClickerAdventure.risk(s,id),"loot",ClickerAdventure.loot(s,id)));
        model.add("route",WebUi.object("active",a.routeActive,"incident",a.routeIncident,"depth",a.routeDepth,"maxDepth",ClickerAdventure.maxDepth(s),"loot",a.routeLoot,"canStart",!a.routeActive&&a.rations>0&&a.contracts>0,"canBank",a.routeActive&&a.routeDepth>0));model.add("routes",choices);
        var artifacts=new JsonArray();
        for(var item:ClickerAdventure.ARTIFACTS){int level=a.artifacts.getOrDefault(item.id(),0);artifacts.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.effect(),"icon",item.icon(),"level",level,"maxLevel",ClickerAdventure.artifactLimit(s),"cost",ClickerAdventure.artifactCost(s,item.id()),"affordable",level<ClickerAdventure.artifactLimit(s)&&a.shards>=ClickerAdventure.artifactCost(s,item.id()),"equipped",a.equipped.contains(item.id()),"canEquip",level>0&&(a.equipped.contains(item.id())||a.equipped.size()<ClickerAdventure.slots(s))));}
        model.add("artifacts",artifacts);
        var trials=new JsonArray();for(String id:ClickerAdventure.CHALLENGES)trials.add(WebUi.object("id",id,"name",ClickerAdventure.challengeName(id),"description",ClickerAdventure.challengeRule(id),"tier",a.challenges.getOrDefault(id,0),"goal",ClickerAdventure.challengeGoal(s,id),"unit",id.equals("manual")?"clics":id.equals("dense")?"blocs":"crédits produits","unlocked",s.prestigeCount>0&&a.challenge.isEmpty()));model.add("trials",trials);
        model.add("challenge",WebUi.object("id",a.challenge,"name",ClickerAdventure.challengeName(a.challenge),"description",ClickerAdventure.challengeRule(a.challenge),"progress",ClickerAdventure.challengeProgress(s),"goal",a.challengeGoal,"manual",Math.max(0,s.totalClicks-a.challengeClicks),"ready",ClickerAdventure.challengeReady(s)));
        var talents=new JsonArray();for(var item:ClickerAdventure.TALENTS){boolean unlocked=(item.currency().equals("cores")?a.rebirths>0:a.singularities>0)&&(item.requires().isEmpty()||ClickerAdventure.owned(s,item.requires()));int balance=item.currency().equals("cores")?a.cores:a.darkStars;talents.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.effect(),"currency",item.currency(),"cost",item.cost(),"requires",item.requires(),"requirement",unlocked?"":item.currency().equals("cores")&&a.rebirths<1?"Après votre première renaissance":item.currency().equals("darkStars")&&a.singularities<1?"Après votre première singularité":"Requiert : "+ClickerAdventure.TALENTS.stream().filter(t->t.id().equals(item.requires())).map(ClickerAdventure.Talent::name).findFirst().orElse("un savoir précédent"),"owned",ClickerAdventure.owned(s,item.id()),"affordable",unlocked&&!ClickerAdventure.owned(s,item.id())&&balance>=item.cost()));}model.add("talents",talents);
        model.add("rebirth",WebUi.object("ready",ClickerAdventure.rebirthReady(s),"gain",ClickerAdventure.rebirthReward(s),"description","Repart à 50 crédits. Réinitialise les monnaies ordinaires, machines, régions, améliorations, recherches et talents d’héritage. Conserve cartes, artefacts, camp, statistiques et savoir de renaissance.","requirements",Math.max(0,ClickerLegacy.resets(s)-a.lastHeritage)+" / 3 nouveaux héritages · "+a.seals+" / 6 sceaux · "+(a.challenges.isEmpty()?"un défi à terminer":"défi terminé")));
        model.add("singularity",WebUi.object("ready",ClickerAdventure.singularityReady(s),"gain",ClickerAdventure.singularityReward(s),"description","Effectue une renaissance et réinitialise aussi les cœurs disponibles et l’arbre de renaissance. Conserve cartes, artefacts, camp, statistiques et maîtrises cosmiques.","requirements",Math.max(0,a.rebirths-a.lastRebirth)+" / 3 nouvelles renaissances · "+a.seals+" / 20 sceaux · "+ClickerAdventure.CHALLENGES.stream().filter(id->a.challenges.getOrDefault(id,0)>0).count()+" / 3 types de défis"));
        return model;
    }
    public static JsonArray nativeActions(ClickerState s){
        var rows=new JsonArray();var a=s.adventure;
        if(a.contract.isEmpty())for(String id:ClickerAdventure.CONTRACTS)rows.add(nativeAction(id,"Contrat : "+ClickerAdventure.contractName(id),"contractStart",false,true));
        else{rows.add(nativeAction("","Récupérer le contrat","contractClaim",false,ClickerAdventure.contractReady(s)));rows.add(nativeAction("","Abandonner le contrat","contractCancel",false,true));}
        if(!a.routeActive)rows.add(nativeAction("","Partir dans les Abysses · 1 ration","routeStart",false,a.contracts>0&&a.rations>0));
        else{for(String id:java.util.List.of("safe","vein","ruin"))rows.add(nativeAction(id,"Passage "+id+" · "+ClickerAdventure.risk(s,id)+" % de risque","routeChoice",false,true));rows.add(nativeAction("","Rentrer · "+a.routeLoot+" fragments","routeBank",false,a.routeDepth>0));}
        for(var item:ClickerAdventure.ARTIFACTS){rows.add(nativeAction(item.id(),item.name()+" · "+ClickerAdventure.artifactCost(s,item.id())+" fragments","artifactCraft",false,a.shards>=ClickerAdventure.artifactCost(s,item.id())&&a.artifacts.getOrDefault(item.id(),0)<ClickerAdventure.artifactLimit(s)));if(a.artifacts.getOrDefault(item.id(),0)>0)rows.add(nativeAction(item.id(),(a.equipped.contains(item.id())?"Retirer ":"Équiper ")+item.name(),"artifactEquip",false,a.equipped.contains(item.id())||a.equipped.size()<ClickerAdventure.slots(s)));}
        for(String id:java.util.List.of("miner","engineer","scout"))rows.add(nativeAction(id,"Métier : "+id,"profession",false,!a.routeActive&&!id.equals(a.profession)));
        if(a.challenge.isEmpty())for(String id:ClickerAdventure.CHALLENGES)rows.add(nativeAction(id,"Épreuve : "+ClickerAdventure.challengeName(id),"challengeStart",true,s.prestigeCount>0));
        else{rows.add(nativeAction("","Terminer l’épreuve","challengeClaim",false,ClickerAdventure.challengeReady(s)));rows.add(nativeAction("","Quitter l’épreuve","challengeCancel",true,true));}
        for(var talent:ClickerAdventure.TALENTS)rows.add(nativeAction(talent.id(),talent.name()+" · "+talent.cost()+" "+talent.currency(),"talentBuy",false,!ClickerAdventure.owned(s,talent.id())));
        return rows;
    }
    private static JsonObject nativeAction(String id,String name,String action,boolean confirm,boolean enabled){return WebUi.object("id",id,"name",name,"action","camp:"+action,"confirm",confirm,"enabled",enabled);}
    private ClickerAdventureModel(){}
}
