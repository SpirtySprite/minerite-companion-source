package kiru.swing.clicker;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class ClickerChecks {
    public static void main(String[] arguments) throws Exception {
        clicks();
        purchases();
        progression();
        claims();
        prestige();
        offline();
        partition();
        malformed();
        randomized();
        System.out.println("KIRU_CLICKER_CHECKS_PASSED click limits, atomic purchases, progression, claims, prestige, offline production, sanitization and 5000 randomized actions");
    }

    private static void clicks() throws Exception {
        var game = fresh();
        require(!game.click(-1), "Negative timestamp accepted");
        for (int index = 0; index < 12; index++) require(game.click(1000), "Click below per-second cap rejected");
        var before = snapshot(game.state());
        require(!game.click(1000) && !game.click(1999), "More than 12 clicks accepted in one second");
        require(before.equals(snapshot(game.state())), "Rejected click changed state");
        require(game.click(2000), "Click window did not expire at exactly one second");
        before = snapshot(game.state());
        require(!game.click(1999), "Backwards timestamp accepted");
        require(before.equals(snapshot(game.state())), "Backwards timestamp changed state");
        require(game.click(2001), "Backwards timestamp poisoned later input");
        near(game.state().totalClicks, 14, "Accepted click accounting");
    }

    private static void readyPurchases(ClickerGame game){
        for(var zone:ClickerCatalog.ZONES)game.state().unlockedZones.add(zone.id());
        for(var machine:ClickerCatalog.MACHINES)game.state().machines.put(machine.id(),5);
        game.state().blocks=1000000;game.state().prestigeCount=2;
    }
    private static void purchases() throws Exception {
        for (var machine : ClickerCatalog.MACHINES) {
            var game = fresh();
            readyPurchases(game);game.state().machines.remove(machine.id());
            double expected = machine.baseCost() * (1 + machine.growth() + machine.growth() * machine.growth());
            near(game.cost(machine.id(), 3), expected, "Geometric machine cost");
            game.state().coins = game.cost(machine.id(), 3);
            require(game.buy(machine.id(), 3), "Exact bulk balance rejected");
            require(game.state().machines.get(machine.id()) == 3, "Bulk quantity changed");
            near(game.state().coins, 0, "Exact bulk cost left a balance");
            game.state().coins = game.cost(machine.id(), 2) * .99;
            var before = snapshot(game.state());
            require(!game.buy(machine.id(), 2), "Unaffordable bulk purchase succeeded");
            require(before.equals(snapshot(game.state())), "Failed bulk purchase was not atomic");
            double two = game.cost(machine.id(), 2);
            game.state().coins = two;
            require(game.maximumAffordable(machine.id(), 1000) == 2, "Maximum affordable quantity is incorrect");
            require(game.buy(machine.id(), 0), "Buy maximum rejected an affordable quantity");
            require(game.state().machines.get(machine.id()) == 5, "Buy maximum bought the wrong amount");
        }
        for (var upgrade : ClickerCatalog.UPGRADES) {
            var game = fresh();readyPurchases(game);
            setBalance(game.state(), upgrade.currency(), game.cost(upgrade.id(), 1));
            require(game.buy(upgrade.id(), 1), "Exact upgrade balance rejected");
            require(game.state().upgrades.get(upgrade.id()) == 1, "Upgrade level incorrect");
            near(game.balance(upgrade.currency()), 0, "Upgrade spent wrong currency or amount");
            game.state().upgrades.put(upgrade.id(), upgrade.maxLevel());
            var before = snapshot(game.state());
            require(!game.buy(upgrade.id(), 1), "Upgrade exceeded catalog level cap");
            require(before.equals(snapshot(game.state())), "Capped upgrade spent funds");
        }
        var game = fresh();
        var before = snapshot(game.state());
        require(!game.buy("missing", 1) && !game.buy(ClickerCatalog.MACHINES.getFirst().id(), -1), "Invalid purchase accepted");
        require(before.equals(snapshot(game.state())), "Invalid purchase changed state");
    }

    private static void progression() throws Exception {
        var game = fresh();
        game.state().coins = ClickerGame.LIMIT;
        game.state().gems = ClickerGame.LIMIT;
        game.state().essence = ClickerGame.LIMIT;
        game.state().stars = ClickerGame.LIMIT;
        var lockedMachine = ClickerCatalog.MACHINES.stream().filter(value -> !game.zoneUnlocked(value.zone())).findFirst().orElseThrow();
        var before = snapshot(game.state());
        require(!game.buy(lockedMachine.id(), 1), "Machine from locked zone purchased");
        require(!game.selectZone(lockedMachine.zone()), "Locked zone selected");
        require(!game.unlockZone("missing"), "Unknown zone unlocked");
        require(before.equals(snapshot(game.state())), "Rejected zone action changed state");
        for(var value:ClickerCatalog.MACHINES)game.state().machines.put(value.id(),5);
        for (int index = 1; index < ClickerCatalog.ZONES.size(); index++) {
            var zone = ClickerCatalog.ZONES.get(index);
            game.state().blocks = Math.max(0, zone.requiredBlocks() - 1);
            require(!game.unlockZone(zone.id()), "Zone block requirement ignored");
            game.state().blocks = zone.requiredBlocks();
            game.state().coins = zone.unlockCost();
            require(game.unlockZone(zone.id()), "Eligible zone did not unlock");
            near(game.state().coins, 0, "Zone unlock cost incorrect");
            require(game.selectZone(zone.id()), "Unlocked zone cannot be selected");
            near(game.nodeHealth(), zone.health(), "Zone selection did not reset node health");
            require(!game.unlockZone(zone.id()), "Zone charged twice");
        }
        var skipped = fresh();
        skipped.state().coins = ClickerGame.LIMIT;
        skipped.state().blocks = ClickerGame.LIMIT;
        require(!skipped.unlockZone(ClickerCatalog.ZONES.get(2).id()), "Zone predecessor requirement ignored");
        for (var research : ClickerCatalog.RESEARCH) {
            var isolated = fresh();
            for(var zone:ClickerCatalog.ZONES)isolated.state().unlockedZones.add(zone.id());isolated.state().prestigeCount=1;
            setBalance(isolated.state(), research.currency(), research.cost());
            if (!research.requires().isEmpty()) {
                before = snapshot(isolated.state());
                require(!isolated.research(research.id()), "Research prerequisite ignored");
                require(before.equals(snapshot(isolated.state())), "Failed prerequisite spent funds");
                isolated.state().research.put(research.requires(), 1);
            }
            require(isolated.research(research.id()), "Eligible research rejected");
            near(isolated.balance(research.currency()), 0, "Research spent wrong amount");
            before = snapshot(isolated.state());
            require(!isolated.research(research.id()), "Research bought twice");
            require(before.equals(snapshot(isolated.state())), "Duplicate research changed state");
        }
    }

    private static void claims() throws Exception {
        for (var objective : java.util.stream.Stream.concat(ClickerCatalog.MISSIONS.stream(), ClickerCatalog.ACHIEVEMENTS.stream()).toList()) {
            var game = fresh();
            game.state().totalCoins = ClickerGame.LIMIT;
            game.state().totalClicks = ClickerGame.LIMIT;
            game.state().blocks = ClickerGame.LIMIT;
            game.state().prestigeCount = 1000000;game.state().packsOpened=1000000;
            for(var upgrade:ClickerCatalog.UPGRADES)game.state().upgrades.put(upgrade.id(),upgrade.maxLevel());
            for (var machine : ClickerCatalog.MACHINES) game.state().machines.put(machine.id(), 10000);
            for (var research : ClickerCatalog.RESEARCH) game.state().research.put(research.id(), 1);
            for (var zone : ClickerCatalog.ZONES) game.state().unlockedZones.add(zone.id());
            require(game.claimable(objective.id()), "Satisfied objective not claimable");
            require(game.claim(objective.id()), "Satisfied objective claim rejected");
            near(game.state().coins, objective.coins(), "Objective coin reward");
            near(game.state().gems, objective.gems(), "Objective gem reward");
            near(game.state().essence, objective.essence(), "Objective essence reward");
            near(game.state().stars, objective.stars(), "Objective star reward");
            var before = snapshot(game.state());
            require(!game.claimable(objective.id()) && !game.claim(objective.id()), "Objective claimed twice");
            require(before.equals(snapshot(game.state())), "Duplicate objective paid rewards");
        }
        var game = fresh();
        require(!game.claim("missing"), "Unknown objective claimed");
        var incomplete = ClickerCatalog.MISSIONS.stream().filter(value -> game.progress(value.id()) < value.target()).findFirst().orElseThrow();
        var before = snapshot(game.state());
        require(!game.claim(incomplete.id()), "Incomplete objective claimed");
        require(before.equals(snapshot(game.state())), "Incomplete objective changed state");
    }

    private static void prestige() throws Exception {
        var game = fresh();
        var state = game.state();
        var before = snapshot(state);
        require(!game.prestige(), "Premature prestige accepted");
        require(before.equals(snapshot(state)), "Rejected prestige changed state");
        state.runCoins = ClickerGame.PRESTIGE_THRESHOLD;
        state.totalCoins = state.runCoins * 3;
        state.coins = state.runCoins;
        state.gems = 123;
        state.essence = 45;
        state.stars = 7;
        state.totalStars = 10;
        state.blocks = 900;
        state.totalClicks = 600;
        state.totalDamage = 12000;
        for (var machine : ClickerCatalog.MACHINES) state.machines.put(machine.id(), 1);
        for (var upgrade : ClickerCatalog.UPGRADES) state.upgrades.put(upgrade.id(), 1);
        var research = ClickerCatalog.RESEARCH.getFirst().id();
        var relic = ClickerCatalog.RELICS.getFirst().id();
        var mission = ClickerCatalog.MISSIONS.getFirst().id();
        var achievement = ClickerCatalog.ACHIEVEMENTS.getFirst().id();
        state.research.put(research, 1);
        state.relics.add(relic);
        state.claimedMissions.add(mission);
        state.claimedAchievements.add(achievement);
        state.unlockedZones.add(ClickerCatalog.ZONES.getLast().id());
        game.selectZone(ClickerCatalog.ZONES.getLast().id());
        game.activate("overdrive", 0);
        double reward = game.prestigeReward();
        require(reward > 0 && game.prestige(), "Eligible prestige rejected");
        near(state.stars, 7 + reward, "Prestige star reward");
        near(state.totalStars, 10 + reward, "Lifetime prestige stars");
        require(state.prestigeCount == 1 && state.runCoins == 0 && state.machines.isEmpty(), "Prestige run reset incomplete");
        require(state.unlockedZones.equals(Set.of(ClickerCatalog.ZONES.getFirst().id())), "Prestige retained zone unlocks");
        require(state.zone.equals(ClickerCatalog.ZONES.getFirst().id()), "Prestige did not select starting zone");
        near(state.nodeHealth, game.nodeMaxHealth(), "Prestige node health");
        require(state.combo == 0 && state.buffUntil == 0 && state.laserUntil == 0, "Prestige retained active effects");
        for (var upgrade : ClickerCatalog.UPGRADES) require(state.upgrades.containsKey(upgrade.id()) == upgrade.currency().equals("stars"), "Prestige upgrade retention incorrect");
        require(state.research.containsKey(research) && state.relics.contains(relic), "Prestige erased persistent progression");
        require(state.claimedMissions.contains(mission) && state.claimedAchievements.contains(achievement), "Prestige erased objective claims");
        near(state.gems, 123, "Prestige gem retention");
        near(state.essence, 45, "Prestige essence retention");
        near(state.blocks, 900, "Prestige lifetime blocks");
        near(state.totalClicks, 600, "Prestige lifetime clicks");
        near(state.totalDamage, 12000, "Prestige lifetime damage");
        near(state.totalCoins, ClickerGame.PRESTIGE_THRESHOLD * 3, "Prestige lifetime coins");
    }

    private static void offline() throws Exception {
        var game = producing();
        double rate = game.passiveDamage();
        require(game.activate("overdrive", 0), "Overdrive could not activate");
        near(game.advanceOffline(ClickerGame.OFFLINE_LIMIT * 10), ClickerGame.OFFLINE_LIMIT, "Offline elapsed cap");
        near(game.state().totalDamage, rate * ClickerGame.OFFLINE_LIMIT * ClickerGame.OFFLINE_EFFICIENCY, "Offline efficiency or active boost isolation");
        near(game.state().offlineSeconds, ClickerGame.OFFLINE_LIMIT, "Offline time accounting");
        require(game.state().buffUntil == 0 && game.state().laserUntil == 0 && game.state().combo == 0, "Offline effects not expired");
        var before = snapshot(game.state());
        for (double seconds : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            near(game.advanceOffline(seconds), 0, "Invalid offline duration accepted");
            game.advance(seconds);
        }
        require(before.equals(snapshot(game.state())), "Invalid elapsed time changed state");
    }

    private static void partition() {
        var whole = producing();
        var parts = producing();
        whole.advance(100);
        for (int index = 0; index < 400; index++) parts.advance(.25);
        near(whole.state().totalDamage, parts.state().totalDamage, "Partition changed passive damage");
        near(whole.state().coins, parts.state().coins, "Partition changed block rewards");
        near(whole.state().gems, parts.state().gems, "Partition changed gem cadence");
        near(whole.state().essence, parts.state().essence, "Partition changed essence cadence");
        near(whole.state().nodeHealth, parts.state().nodeHealth, "Partition changed remaining health");
        near(whole.state().blocks, parts.state().blocks, "Partition changed mined blocks");
        require(whole.state().rewardCycle == parts.state().rewardCycle, "Partition changed reward cycle");
    }

    private static void malformed() throws Exception {
        var state = new ClickerState();
        for (Field field : ClickerState.class.getFields()) if (field.getType() == double.class) field.setDouble(state, Double.NaN);
        state.coins = Double.POSITIVE_INFINITY;
        state.gems = -Double.MAX_VALUE;
        state.zone = "missing";
        state.machines.put("missing", Integer.MAX_VALUE);
        state.machines.put(ClickerCatalog.MACHINES.getFirst().id(), Integer.MAX_VALUE);
        state.upgrades.put(ClickerCatalog.UPGRADES.getFirst().id(), -3);
        state.research.put("missing", 1);
        state.unlockedZones = null;
        state.claimedMissions = null;
        state.claimedAchievements = null;
        state.relics = null;
        state.combo = Integer.MAX_VALUE;
        state.prestigeCount = -1;
        state.rewardCycle = -1;
        state.seed = 0;
        var game = new ClickerGame(state);
        bounded(game);
        require(!state.machines.containsKey("missing") && !state.research.containsKey("missing"), "Unknown saved catalog entries survived");
        require(state.machines.get(ClickerCatalog.MACHINES.getFirst().id()) <= 10000, "Saved machine count not capped");
        require(state.upgrades.get(ClickerCatalog.UPGRADES.getFirst().id()) == 0, "Negative upgrade level survived");
        require(state.seed != 0 && state.prestigeCount == 0 && state.combo <= 25, "Malformed scalar state survived");
        state.machines = null;
        state.upgrades = null;
        state.research = null;
        game.sanitize();
        bounded(game);
        for (var machine : ClickerCatalog.MACHINES) state.machines.put(machine.id(), 10000);
        for (var upgrade : ClickerCatalog.UPGRADES) state.upgrades.put(upgrade.id(), upgrade.maxLevel());
        state.totalStars = ClickerGame.LIMIT;
        state.coins = ClickerGame.LIMIT;
        for (int index = 0; index < 20; index++) {
            game.advance(Double.MAX_VALUE);
            game.advanceOffline(Double.MAX_VALUE);
            game.click(index * 1000L);
            bounded(game);
        }
        require(game.cost(ClickerCatalog.MACHINES.getFirst().id(), Integer.MAX_VALUE) <= ClickerGame.LIMIT, "High machine cost exceeded bound");
    }

    private static void randomized() throws Exception {
        var game = fresh();
        var random = new Random(0x6d696e65L);
        long now = 0;
        for (int index = 0; index < 5000; index++) {
            now += random.nextInt(160);
            switch (random.nextInt(10)) {
                case 0 -> game.click(now);
                case 1 -> game.advance(random.nextDouble() * 60);
                case 2 -> game.advanceOffline(random.nextDouble() * 1000);
                case 3 -> game.buy(ClickerCatalog.MACHINES.get(random.nextInt(ClickerCatalog.MACHINES.size())).id(), random.nextInt(12));
                case 4 -> game.buy(ClickerCatalog.UPGRADES.get(random.nextInt(ClickerCatalog.UPGRADES.size())).id(), random.nextInt(4));
                case 5 -> game.research(ClickerCatalog.RESEARCH.get(random.nextInt(ClickerCatalog.RESEARCH.size())).id());
                case 6 -> {
                    String zone = ClickerCatalog.ZONES.get(random.nextInt(ClickerCatalog.ZONES.size())).id();
                    game.unlockZone(zone);
                    game.selectZone(zone);
                }
                case 7 -> game.claim(ClickerCatalog.MISSIONS.get(random.nextInt(ClickerCatalog.MISSIONS.size())).id());
                case 8 -> game.activate(random.nextBoolean() ? "overdrive" : "laser", now);
                case 9 -> game.prestige();
            }
            bounded(game);
        }
    }

    private static ClickerGame fresh() { return new ClickerGame(new ClickerState()); }

    private static ClickerGame producing() {
        var game = fresh();
        game.state().machines.put(ClickerCatalog.MACHINES.getFirst().id(), 1);
        for (var relic : ClickerCatalog.RELICS) game.state().relics.add(relic.id());
        return game;
    }

    private static Map<String, Object> snapshot(ClickerState state) throws Exception {
        var result = new HashMap<String, Object>();
        for (Field field : ClickerState.class.getFields()) {
            Object value = field.get(state);
            if (value instanceof Map<?, ?> map) value = new HashMap<>(map);
            if (value instanceof Set<?> set) value = new HashSet<>(set);
            result.put(field.getName(), value);
        }
        return result;
    }

    private static void setBalance(ClickerState state, String currency, double value) throws Exception {
        ClickerState.class.getField(currency).setDouble(state, value);
    }

    private static void bounded(ClickerGame game) throws Exception {
        var state = game.state();
        for (Field field : ClickerState.class.getFields()) {
            if (field.getType() != double.class) continue;
            double value = field.getDouble(state);
            require(Double.isFinite(value) && value >= 0 && value <= ClickerGame.LIMIT, "Unbounded state field: " + field.getName());
        }
        require(state.nodeHealth > 0 && state.nodeHealth <= game.nodeMaxHealth(), "Node health outside zone range");
        for (int count : state.machines.values()) require(count >= 0 && count <= 10000, "Invalid machine ownership");
        for (var entry : state.upgrades.entrySet()) require(entry.getValue() >= 0 && entry.getValue() <= ClickerCatalog.upgrade(entry.getKey()).maxLevel(), "Invalid upgrade ownership");
        for (double value : new double[]{game.clickDamage(), game.passiveDamage(), game.rewardPerBlock(), game.multiplier()}) require(Double.isFinite(value) && value >= 0 && value <= ClickerGame.LIMIT, "Unbounded derived production");
    }

    private static void near(double actual, double expected, String message) {
        require(Double.isFinite(actual) && Math.abs(actual - expected) <= Math.max(1e-8, Math.abs(expected) * 1e-10), message + ": " + actual + " != " + expected);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
