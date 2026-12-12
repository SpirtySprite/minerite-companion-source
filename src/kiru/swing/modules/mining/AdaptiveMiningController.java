package kiru.swing.modules.mining;

/** Decisions independent of Minecraft, input hooks, persistence and rendering. */
public final class AdaptiveMiningController {
    public record Observation(boolean paused, boolean toolReady, boolean toolCritical,
            boolean displaced, boolean damaged, boolean pathReady, boolean blocked,
            boolean aligned, boolean targetReady, boolean forward, boolean mine,
            Float alternative, double distanceSinceRecovery) {}
    public record Decision(boolean forward, boolean mine, boolean stop, boolean turned, String reason) {}
    private float yaw;
    private int recoveries;
    private boolean turning;
    public void start(float direction) { yaw=MiningAim.wrap(direction);recoveries=0;turning=false; }
    public float yaw() { return yaw; }
    public Decision tick(Observation o) {
        if(o.displaced())return stopped("Téléportation détectée");
        if(o.damaged())return stopped("Dégâts reçus : reprenez la main");
        if(o.mine()&&!o.toolReady())return stopped("Tenez une pioche pour miner");
        if(o.mine()&&o.toolCritical())return stopped("Pioche presque cassée");
        if(o.paused())return new Decision(false,false,false,false,"En pause pendant l’interface");
        if(o.distanceSinceRecovery()>2)recoveries=0;
        if(turning&&!o.aligned())return new Decision(false,false,false,false,"Alignement sur le passage libre");
        turning=false;
        if(o.forward()&&(!o.pathReady()||o.blocked())) {
            if(o.alternative()==null||recoveries>=4)return stopped("Aucun passage sûr : minage arrêté");
            yaw=MiningAim.wrap(o.alternative());recoveries++;turning=true;
            return new Decision(false,false,false,true,"Contournement : changement de direction");
        }
        String activity=o.mine()?(o.targetReady()?"Minage adaptatif : visée et allure automatiques":"Recherche d’un bloc accessible")
                :"Marche automatique";
        return new Decision(o.forward()&&o.aligned()&&o.pathReady(),o.mine()&&o.aligned()&&o.targetReady(),
            false,false,activity);
    }
    private static Decision stopped(String reason) { return new Decision(false,false,true,false,reason); }
}
