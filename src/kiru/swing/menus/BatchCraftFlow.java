package kiru.swing.menus;

 
public final class BatchCraftFlow {
    public enum Action { NONE, FILL_MAX, TAKE_MAX }
    private enum Phase { STOPPED, FILL, TAKE, WAIT_FILL, WAIT_TAKE }
    private Phase phase=Phase.STOPPED;
    private int revision,deadline;
    public void start(boolean resultReady){phase=resultReady?Phase.TAKE:Phase.FILL;}
    public void stop(){phase=Phase.STOPPED;}
    public boolean active(){return phase!=Phase.STOPPED;}
    public Action next(int currentRevision,int tick,boolean resultReady,boolean craftable,boolean space){
        if(!active())return Action.NONE;
        if(!space){stop();return Action.NONE;}
        if(phase==Phase.WAIT_FILL||phase==Phase.WAIT_TAKE){
            if(tick>=deadline){stop();return Action.NONE;}
            if(currentRevision==revision)return Action.NONE;
            if(phase==Phase.WAIT_FILL){if(!resultReady)return Action.NONE;phase=Phase.TAKE;}
            else phase=Phase.FILL;
        }
        if(phase==Phase.FILL){
            if(!craftable){stop();return Action.NONE;}
            revision=currentRevision;deadline=tick+100;phase=Phase.WAIT_FILL;return Action.FILL_MAX;
        }
        if(phase==Phase.TAKE){
            if(!resultReady){stop();return Action.NONE;}
            revision=currentRevision;deadline=tick+100;phase=Phase.WAIT_TAKE;return Action.TAKE_MAX;
        }
        return Action.NONE;
    }
}
