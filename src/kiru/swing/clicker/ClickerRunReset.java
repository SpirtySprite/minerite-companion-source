package kiru.swing.clicker;

public final class ClickerRunReset {
    public enum Layer {ASCENSION,HERITAGE,RENAISSANCE}
    public static void reset(ClickerState state,Layer layer){
        state.coins=50;state.runCoins=0;state.machines.clear();
        if(layer==Layer.ASCENSION)state.upgrades.entrySet().removeIf(entry->{var upgrade=ClickerCatalog.upgrade(entry.getKey());return upgrade==null||!upgrade.currency().equals("stars");});
        else{
            state.gems=state.essence=state.stars=0;state.upgrades.clear();
            state.research.entrySet().removeIf(entry->!ClickerLegacy.validKey(entry.getKey()));
            if(layer==Layer.RENAISSANCE){state.research.remove("legacy_crowns");for(var node:ClickerLegacy.NODES)state.research.remove(node.id());}
        }
        state.unlockedZones.clear();state.unlockedZones.add("quarry");state.zone="quarry";
        state.nodeHealth=ClickerCatalog.zone("quarry").health()*ClickerAdventure.healthFactor(state);
        if(state.adventure!=null)state.adventure.boostHits=0;
        state.combo=0;state.comboUntil=state.buffUntil=state.laserUntil=state.buffCooldown=state.laserCooldown=0;
    }
    private ClickerRunReset(){}
}
