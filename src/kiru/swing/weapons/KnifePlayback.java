package kiru.swing.weapons;

public final class KnifePlayback {
    public record Sample(String clip,double seconds,boolean loop){}
    private String clip="opening";
    private double started;
    private boolean equipped,closed,attacking;
    public void reset(){equipped=false;closed=false;attacking=false;}
    public void play(String next,double now){
        if(!java.util.Set.of("opening","closing","inspect","fan","aerial").contains(next))return;
        equipped=true;clip=next;started=now;closed=next.equals("closing");
    }
    public Sample sample(double now,boolean attack){
        if(!equipped){equipped=true;play("opening",now);}
        if(attack&&!attacking&&now-started>=duration(clip))play(closed?"opening":"fan",now);
        attacking=attack;
        double elapsed=Math.max(0,now-started);
        return elapsed<duration(clip)?new Sample("vesper."+clip,elapsed,false):new Sample("vesper.idle_"+(closed?"closed":"open"),elapsed-duration(clip),true);
    }
    public void flourish(double now){play(closed?"opening":"inspect",now);}
    public void fold(double now){play(closed?"opening":"closing",now);}
    private static double duration(String clip){return switch(clip){case "opening"->1.4;case "closing"->1.35;case "fan"->2.4;case "aerial"->2.8;case "inspect"->4.2;default->0;};}
}
