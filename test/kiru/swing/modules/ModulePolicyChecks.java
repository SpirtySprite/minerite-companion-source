package kiru.swing.modules;

public final class ModulePolicyChecks {
    public static void main(String[] args){
        var empty=ModulePolicy.parse("{\"schema\":1,\"disabled\":{}}");require(empty.isEmpty(),"Empty policy must allow everything");
        var rules=ModulePolicy.parse("{\"schema\":1,\"disabled\":{\"auto\":{\"reason\":\"Maintenance\"},\"zoom\":{\"reason\":\"Incompatibilité\",\"minimum\":\"1.43.0-beta.1\",\"maximum\":\"1.43.0\"},\"future-module\":{\"reason\":\"New client only\"}}}");
        require(ModulePolicy.applicable(rules,"1.42.1").keySet().equals(java.util.Set.of("auto")),"Older supported clients must receive global blocks");
        require(ModulePolicy.applicable(rules,"1.43.0-beta.1").size()==2,"Inclusive prerelease lower bound");
        require(ModulePolicy.applicable(rules,"1.43.0").size()==2,"Inclusive stable upper bound");
        require(ModulePolicy.applicable(rules,"1.43.1").keySet().equals(java.util.Set.of("auto")),"Unaffected versions must remain enabled");
        reject("{\"schema\":2,\"disabled\":{}}");
        reject("{\"schema\":1,\"disabled\":{\"auto\":{\"reason\":\"\"}}}");
        reject("{\"schema\":1,\"disabled\":{\"auto\":{\"reason\":\"Bad\\nmessage\"}}}");
        reject("{\"schema\":1,\"disabled\":{\"auto\":{\"reason\":\"Bad range\",\"minimum\":\"2.0.0\",\"maximum\":\"1.0.0\"}}}");
        reject("{\"schema\":1,\"disabled\":{\"auto\":{\"reason\":\"Bad version\",\"minimum\":\"latest\"}}}");
        reject(" ".repeat(32769));
        require(ModulePolicy.applicable(empty,"1.43.0").isEmpty(),"Removing a rule must restore availability");
        System.out.println("MODULE_POLICY_CHECKS_PASSED global blocks, version bounds, prereleases, forward compatibility, invalid policy rejection and re-enabling");
    }
    private static void reject(String json){try{ModulePolicy.parse(json);throw new AssertionError("Invalid policy accepted");}catch(RuntimeException expected){}}
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
