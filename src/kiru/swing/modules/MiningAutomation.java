package kiru.swing.modules;

import net.minecraft.client.KeyMapping;

public final class MiningAutomation {
    public static boolean active(){return AutoMining.active()||SmartMining.active();}
    public static boolean mining(){return SmartMining.active()?SmartMining.mining():AutoMining.active()&&ModuleSettings.data.autoMining.mine&&(!AutoMining.optimising()||AutoMining.aimAligned());}
    public static boolean optimising(){return SmartMining.active()||AutoMining.optimising();}
    public static boolean controllingView(){return SmartMining.active()||AutoMining.optimising();}
    public static boolean input(KeyMapping key,boolean physical){return SmartMining.active()?SmartMining.input(key,physical):AutoMining.input(key,physical);}
    private MiningAutomation(){}
}
