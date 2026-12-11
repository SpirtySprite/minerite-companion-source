package kiru.swing.clicker;

public final class ClickerNumericChecks {
    public static void main(String[] arguments) {
        saturatedPurchases();
        lockedMaximum();
        largeRewardCycle();
        System.out.println("KIRU_CLICKER_NUMERIC_CHECKS_PASSED saturated prices, maximum purchases, zone restrictions and large reward cadence");
    }

    private static void saturatedPurchases() {
        for (var machine : ClickerCatalog.MACHINES) {
            var game = new ClickerGame(new ClickerState());
            var state = game.state();
            state.unlockedZones.add(machine.zone());
            for(var previous:ClickerCatalog.MACHINES)state.machines.put(previous.id(),5);
            int firstUnaffordable = 0;
            while (machine.baseCost() * Math.pow(machine.growth(), firstUnaffordable) <= ClickerGame.LIMIT) firstUnaffordable++;
            state.machines.put(machine.id(), firstUnaffordable);
            state.coins = ClickerGame.LIMIT;
            require(game.cost(machine.id(), 1) == ClickerGame.LIMIT, "Display price exceeded its finite limit");
            require(game.maximumAffordable(machine.id(), 1000) == 0, "Saturated single price became affordable");
            require(!game.buy(machine.id(), 1) && !game.buy(machine.id(), 0), "Saturated price allowed a purchase");
            require(state.coins == ClickerGame.LIMIT && state.machines.get(machine.id()) == firstUnaffordable, "Rejected saturated purchase changed state");

            int owned = firstUnaffordable - 10;
            state.machines.put(machine.id(), owned);
            int expected = 0;
            double cumulative = 0;
            while (expected < 1000) {
                double next = machine.baseCost() * Math.pow(machine.growth(), owned + expected);
                if (cumulative + next > ClickerGame.LIMIT) break;
                cumulative += next;
                expected++;
            }
            require(expected > 0 && expected < 1000, "Invalid price boundary fixture");
            require(!game.buy(machine.id(), 1000), "Saturated bulk price accepted an unaffordable batch");
            require(state.coins == ClickerGame.LIMIT && state.machines.get(machine.id()) == owned, "Rejected bulk purchase was not atomic");
            require(game.maximumAffordable(machine.id(), 1000) == expected, "Buy maximum crossed the true geometric price boundary");
            require(game.buy(machine.id(), 0), "Affordable maximum purchase rejected");
            require(state.machines.get(machine.id()) == owned + expected, "Maximum purchase bought the wrong quantity");
            require(state.coins >= 0 && state.coins < ClickerGame.LIMIT, "Maximum purchase did not spend its true cost");
        }
    }

    private static void lockedMaximum() {
        var game = new ClickerGame(new ClickerState());
        game.state().coins = ClickerGame.LIMIT;
        for (var machine : ClickerCatalog.MACHINES) {
            if (!game.zoneUnlocked(machine.zone())) require(game.maximumAffordable(machine.id(), 1000) == 0, "Locked machine advertised an available purchase");
        }
    }

    private static void largeRewardCycle() {
        var game = new ClickerGame(new ClickerState());
        var state = game.state();
        state.machines.put(ClickerCatalog.MACHINES.getFirst().id(), 1);
        state.totalStars = ClickerGame.LIMIT;
        state.rewardCycle = 24;
        double broken = Math.floor(game.passiveDamage() / game.nodeMaxHealth());
        int expectedCycle = (int) ((broken % 25 + 24) % 25);
        game.advance(1);
        require(state.rewardCycle == expectedCycle, "Large block batch erased the previous reward cycle");
        require(Double.isFinite(state.gems) && state.gems >= 0 && Double.isFinite(state.essence) && state.essence >= 0, "Large reward batch produced invalid currency");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
