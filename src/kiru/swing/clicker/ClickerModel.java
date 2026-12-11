package kiru.swing.clicker;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import kiru.swing.web.WebUi;

public final class ClickerModel {
    public static JsonObject create(String tab){
        var game=ClickerRuntime.game();var s=game.state();var zone=ClickerCatalog.zone(s.zone);
        var model=WebUi.page("clicker","Mine de poche","Votre mine, vos découvertes, votre héritage");
        model.addProperty("tab",tab);model.addProperty("enabled",ClickerRuntime.enabled());model.addProperty("canEnable",ClickerRuntime.canEnable());model.addProperty("notice",ClickerRuntime.notice());model.addProperty("sequence",ClickerRuntime.sequence());
        model.add("currencies",WebUi.object("coins",s.coins,"gems",s.gems,"essence",s.essence,"stars",s.stars));
        model.add("stats",WebUi.object("damage",game.clickDamage(),"passive",game.passiveDamage(),"blocks",s.blocks,"clicks",s.totalClicks,"prestiges",s.prestigeCount,"combo",s.combo,"zonesUnlocked",s.unlockedZones.size(),"researchCount",game.metric("research"),"multiplier",game.multiplier()));
        model.add("node",WebUi.object("name",zone.name(),"hp",s.nodeHealth,"maxHp",game.nodeMaxHealth(),"progress",1-s.nodeHealth/game.nodeMaxHealth(),"art",ClickerArtwork.ore(s.zone),"zone",s.zone,"serial",s.nodeSerial,"reward",game.rewardPerBlock(),"color",zone.color()));
        var machines=new JsonArray();
        for(var item:ClickerCatalog.MACHINES){int owned=s.machines.getOrDefault(item.id(),0);var row=purchase(item.id(),item.name(),item.description(),item.icon(),owned,game.cost(item.id(),1),game.cost(item.id(),10),"coins",game.machineUnlocked(item.id()),game);row.addProperty("rate",game.machineDamage(item.id()));row.addProperty("requirement",game.unlockReason(item.id()));row.addProperty("zone",ClickerCatalog.zone(item.zone()).name());row.addProperty("maxed",owned>=10000);machines.add(row);}
        model.add("machines",machines);
        var upgrades=new JsonArray();
        for(var item:ClickerCatalog.UPGRADES){int owned=s.upgrades.getOrDefault(item.id(),0);var row=purchase(item.id(),item.name(),item.description(),item.icon(),owned,game.cost(item.id(),1),game.cost(item.id(),10),item.currency(),game.upgradeUnlocked(item.id()),game);row.addProperty("kind",item.kind());row.addProperty("effect",effect(item));row.addProperty("requirement",game.unlockReason(item.id()));row.addProperty("maxLevel",item.maxLevel());row.addProperty("maxed",owned>=item.maxLevel());upgrades.add(row);}
        model.add("upgrades",upgrades);
        var research=new JsonArray();
        for(var item:ClickerCatalog.RESEARCH){boolean owned=s.research.containsKey(item.id()),unlocked=game.researchUnlocked(item.id());var row=purchase(item.id(),item.name(),item.description(),item.icon(),owned?1:0,item.cost(),item.cost(),item.currency(),unlocked,game);row.addProperty("requirement",game.unlockReason(item.id()));row.addProperty("owned",owned);row.addProperty("requires",item.requires().isEmpty()?"":ClickerCatalog.research(item.requires()).name());research.add(row);}
        model.add("research",research);
        var zones=new JsonArray();
        for(var item:ClickerCatalog.ZONES){int index=ClickerCatalog.ZONES.indexOf(item);boolean unlocked=game.zoneUnlocked(item.id()),available=game.zoneAvailable(item.id());zones.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"unlocked",unlocked,"selected",s.zone.equals(item.id()),"cost",item.unlockCost(),"currency","coins","art",ClickerArtwork.ore(item.id()),"requiredBlocks",item.requiredBlocks(),"requirement",game.zoneUnlockReason(item.id()),"available",available,"affordable",available&&s.blocks>=item.requiredBlocks()&&s.coins>=item.unlockCost(),"health",item.health(),"reward",item.reward()));}
        model.add("zones",zones);
        var objectives=new JsonArray();for(var item:ClickerCatalog.MISSIONS)objectives.add(objective(item,game,"mission"));for(var item:ClickerCatalog.ACHIEVEMENTS)objectives.add(objective(item,game,"achievement"));model.add("achievements",objectives);
        var relics=new JsonArray();for(var item:ClickerCatalog.RELICS)relics.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"icon",ClickerArtwork.icon(item.icon()),"unlocked",s.relics.contains(item.id()),"target",item.blocks(),"progress",s.blocks,"bonus",item.bonus()));model.add("relics",relics);
        var abilities=new JsonArray();
        abilities.add(WebUi.object("id","overdrive","name","Surcharge","description","Tous les dégâts ×3 pendant 15 s. Recharge de 90 s.","remaining",Math.ceil(Math.max(0,s.buffCooldown-s.gameSeconds)),"activeRemaining",Math.ceil(Math.max(0,s.buffUntil-s.gameSeconds)),"duration",15,"ready",s.gameSeconds>=s.buffCooldown,"cost",0,"currency","essence","icon","drill"));
        abilities.add(WebUi.object("id","laser","name","Rayon de forge","description","Dégâts au clic ×4 pendant 20 s. Coût : 5 essences.","remaining",Math.ceil(Math.max(0,s.laserCooldown-s.gameSeconds)),"activeRemaining",Math.ceil(Math.max(0,s.laserUntil-s.gameSeconds)),"duration",20,"ready",s.gameSeconds>=s.laserCooldown&&s.essence>=5,"cost",5,"currency","essence","icon","foundry"));model.add("abilities",abilities);
        model.add("prestige",WebUi.object("gain",game.prestigeReward(),"requirement",ClickerGame.PRESTIGE_THRESHOLD,"progress",s.runCoins,"multiplier",game.multiplier(),"ready",game.prestigeReward()>0&&s.adventure.challenge.isEmpty(),"description","Repartir avec 50 crédits. Conserve gemmes, essence, étoiles, recherches, reliques et récompenses réclamées. Réinitialise machines, zones et améliorations payées hors étoiles."));
        var packs=new JsonArray();
        for(var item:ClickerPacks.PACKS)packs.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"icon",switch(item.id()){case "minerite","prospection"->"pack-field";case "crystal"->"pack-crystal";default->"pack-ancestral";},"currency",item.currency(),"cost",ClickerPacks.cost(s,item.id()),"unlocked",ClickerPacks.unlocked(s,item.id()),"requirement",ClickerPacks.unlockReason(s,item.id()),"count",ClickerPacks.packCount(s,item.id()),"affordable",ClickerPacks.affordable(s,item.id()),"cards",item.cards()));
        model.add("packs",packs);
        var cards=new JsonArray();
        for(var item:ClickerPacks.CARDS)cards.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"icon",ClickerArtwork.icon(item.icon()),"level",ClickerPacks.level(s,item.id()),"copies",ClickerPacks.count(s,item.id()),"maxCopies",ClickerPacks.MAX_COPIES,"next",ClickerPacks.nextMilestone(s,item.id()),"bonus",item.power()*ClickerPacks.level(s,item.id()),"family",item.family()));
        model.add("cards",cards);model.addProperty("packNotice",ClickerRuntime.packNotice());
        model.add("packProgress",WebUi.object("server",s.miningPackRemainder,"serverTarget",ClickerPacks.MINING_INTERVAL,"clicker",ClickerPacks.clickerProgress(s),"clickerTarget",ClickerPacks.clickerTarget(s),"blockMilestone",ClickerPacks.nextClickerMilestone(s)));
        var legacyNodes=new JsonArray();
        for(var item:ClickerLegacy.NODES)legacyNodes.add(WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"icon",ClickerArtwork.icon(item.icon()),"cost",item.cost(),"owned",ClickerLegacy.owned(s,item.id()),"requires",item.requires(),"affordable",ClickerLegacy.crowns(s)>=item.cost()&&(item.requires().isEmpty()||ClickerLegacy.owned(s,item.requires()))));
        model.add("legacy",WebUi.object("ready",ClickerLegacy.ready(s),"gain",ClickerLegacy.reward(s),"crowns",ClickerLegacy.crowns(s),"resets",ClickerLegacy.resets(s),"stars",ClickerLegacy.requiredStars(s),"remaining",ClickerLegacy.ascensionsRemaining(s),"description","Réinitialise monnaies, machines, régions, améliorations et recherches ordinaires. Conserve cartes, paquets, reliques, objectifs, bonus des éclats acquis et arbre d’héritage."));
        model.add("legacyNodes",legacyNodes);
        model.add("adventure",ClickerAdventureModel.create(game));
        if(tab.equals("camp"))model.add("campActions",ClickerAdventureModel.nativeActions(s));
        model.add("offline",WebUi.object("seconds",ClickerRuntime.offlineSeconds(),"coins",ClickerRuntime.offlineCoins(),"blocks",ClickerRuntime.offlineBlocks()));
        return model;
    }
    private static String effect(ClickerCatalog.Upgrade item){
        String percent=String.format(java.util.Locale.FRANCE,"%.0f",item.power()*100);
        return switch(item.kind()){
            case "click"->"Dégâts par clic : +"+percent+" % de base";
            case "passive"->"Production des machines : +"+percent+" % de base";
            case "reward"->"Crédits par bloc : +"+percent+" % de base";
            case "gems"->"Gemmes gagnées : +"+percent+" % de base";
            case "essence"->"Essence gagnée : +"+percent+" % de base";
            case "crit"->"Chance critique : +"+percent+" point(s)";
            case "combo"->"Bonus de l’élan : +"+percent+" % par niveau";
            default->"Tous les dégâts : +"+percent+" % de base";
        };
    }
    private static JsonObject purchase(String id,String name,String description,String icon,int level,double cost,double cost10,String currency,boolean unlocked,ClickerGame game){return WebUi.object("id",id,"name",name,"description",description,"icon",ClickerArtwork.icon(icon),"level",level,"cost",cost,"cost10",cost10,"currency",currency,"unlocked",unlocked,"affordable",unlocked&&game.balance(currency)>=cost,"affordable10",unlocked&&game.balance(currency)>=cost10);}
    private static JsonObject objective(ClickerCatalog.Objective item,ClickerGame game,String type){return WebUi.object("id",item.id(),"name",item.name(),"description",item.description(),"progress",game.progress(item.id()),"target",item.target(),"claimed",game.claimed(item.id()),"ready",game.claimable(item.id()),"reward",item.gems()>0?item.gems():item.coins(),"currency",item.gems()>0?"gems":"coins","rewards",WebUi.object("coins",item.coins(),"gems",item.gems(),"essence",item.essence(),"stars",item.stars()),"type",type);}
    private ClickerModel(){}
}
