package kiru.swing;

public final class SwingChecks {
    public static void main(String[] arguments) {
        for (int index = 0; index <= 1000; index++) {
            var right = ChopMotion.sample(index / 1000.0, 1, 1);
            var left = ChopMotion.sample(index / 1000.0, -1, 1);
            require(right.x() == -left.x() && right.y() == left.y() && right.z() == left.z(), "Hand translations do not mirror");
            require(right.pitch() == left.pitch() && right.yaw() == -left.yaw() && right.roll() == -left.roll(), "Hand rotations do not mirror");
            require(Double.isFinite(right.pitch()) && right.pitch() >= -44.001 && right.pitch() <= 13.001, "Swing exceeds compact angle");
            require(Math.abs(right.x()) <= .06001 && Math.abs(right.y()) <= .14001 && Math.abs(right.z()) <= .07501, "Swing exceeds compact travel");
            require(Math.abs(right.yaw()) <= 8.001 && Math.abs(right.roll()) <= 12.001, "Swing exceeds diagonal arc");
        }
        for (double progress : new double[]{0, 1, -5, 2, Double.NaN}) {
            var motion = ChopMotion.sample(progress, 1, 1);
            require(isIdle(motion), "Idle pose changed");
        }
        require(isIdle(ChopMotion.sample(.4, 1, 0)), "Zero strength is not idle");
        for (double knot : new double[]{.18, .38, .46, .62, .80}) {
            double before = ChopMotion.sample(knot - .000001, 1, 1).pitch();
            double after = ChopMotion.sample(knot + .000001, 1, 1).pitch();
            require(Math.abs(before - after) < .00001, "Animation curve has a discontinuity");
        }
        require(TargetModels.matches("nexo", "commun_pickaxe", true), "Minerite tier not selected");
        require(TargetModels.matches("nexo", "ultime_pickaxe", true), "Last tier not selected");
        require(!TargetModels.matches("nexo", "commun_pickaxe", false), "Original server model modified without Kiru pack");
        require(!TargetModels.matches("minecraft", "diamond_pickaxe", true), "Vanilla item animation modified");
        require(!TargetModels.matches("nexo", "skin_panda_pickaxe", true), "Cosmetic skin animation modified");
        require(TargetModels.matches("astrea", "pickaxes/20_eternal", false), "Astrea Eternal not selected");
        var french = java.util.List.of("Pioche", "Objectifs d’évolution :", "✗ Atteindre le niveau max 32/100",
                "✗ Posséder 1 lingot(s) \uE123 0/1", "✗ Posséder 2 lingot(s) \uE124 0/2",
                "✗ Miner 16 fragments \uE125 6/16", "✗ Miner 250 débris 34/250", "", "Prix 100");
        require(ObjectiveLines.select(french).equals(java.util.List.of(1, 2, 3, 4, 5, 6)), "French evolution lore not parsed");
        require(ObjectiveLines.select(java.util.List.of("Progression objectives:", "✓ Reach level 100/100", "Evolution cost: 250$")).equals(java.util.List.of(0, 1)), "Objective section boundary failed");
        require(ObjectiveLines.select(java.util.List.of("Fortune 4", "Level 32/100")).isEmpty(), "Non-objective lore selected");
        require(ObjectiveLines.select(java.util.List.of("Objectifs d'évolution :")).isEmpty(), "Empty objectives selected");
        require(ObjectiveLines.select(java.util.List.of("Objectifs d'évolution :", "✓ Miner 250 débris 250/250")).equals(java.util.List.of(0, 1)), "Completed objectives lost");
        require(ObjectiveLines.select(java.util.List.of("Objectifs d’évolution :", "✗ Atteindre le niveau max 66/100",
                "✗ Posséder 1 lingot(s) \uE123 0/1", "✗ Posséder 2 lingot(s) \uE124 0/2",
                "✓ Miner 16 fragments \uE125", "✗ Miner 250 débris 109/250", "Prix : 100$")).equals(java.util.List.of(0, 1, 2, 3, 4, 5)),
                "Completed objective without counter hid following objective");
        System.out.println("KIRU_SWING_CHECKS_PASSED 1001 motion samples, mirrored hands, smooth phases, idle poses and item scope");
    }

    private static boolean isIdle(ChopMotion.Frame frame) {
        return frame.x() == 0 && frame.y() == 0 && frame.z() == 0 && frame.pitch() == 0 && frame.yaw() == 0 && frame.roll() == 0;
    }

    private static void require(boolean value, String message) { if (!value) { throw new IllegalStateException(message); } }
}
