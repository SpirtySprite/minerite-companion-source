package kiru.swing.alerts;

import com.google.gson.JsonParser;
import java.util.Map;

public final class AlertChecks {
    public static void main(String[] args) {
        var ore = Map.of("instrument", "basedrum", "note", "7", "powered", "false");
        require(StateRules.variant(ore::get, "instrument=basedrum,note=7,powered=false"), "Custom ore state not recognized");
        require(!StateRules.variant(ore::get, "instrument=basedrum,note=8,powered=false"), "Different ore state matched");
        require(StateRules.variant(ore::get, "powered=false,instrument=basedrum,note=7"), "Property order changed matching");
        require(!StateRules.variant(ore::get, "missing=true"), "Unknown property matched");
        require(StateRules.condition(ore::get, JsonParser.parseString("{\"OR\":[{\"note\":\"6\"},{\"note\":\"7|8\"}],\"powered\":\"false\"}")), "Multipart OR/alternatives failed");
        require(!StateRules.condition(ore::get, JsonParser.parseString("{\"AND\":[{\"note\":\"7\"},{\"powered\":\"true\"}]}")), "Multipart AND matched incorrectly");
        int matches = 0;
        for (int note = 0; note < 25; note++) {
            var state = Map.of("instrument", "basedrum", "note", String.valueOf(note), "powered", "false");
            for (int custom = 4; custom <= 23; custom++) {
                if (StateRules.variant(state::get, "instrument=basedrum,note=" + custom + ",powered=false")) { matches++; }
            }
        }
        require(matches == 20, "20 Minerite ore states overlap or are missing");
        System.out.println("KIRU_ALERT_CHECKS_PASSED custom state variants, property order, multipart OR/AND and 20 distinct ore states");
    }
    private static void require(boolean condition, String message) { if (!condition) { throw new IllegalStateException(message); } }
}
