package kiru.swing.cosmetics;

public final class CosmeticAnimator {
    private final CosmeticMesh mesh;
    private String clip="";
    private double changed;
    private float[] last,from;
    public CosmeticAnimator(CosmeticMesh mesh){this.mesh=mesh;}
    public float[] sample(String next,double seconds,double now,boolean loop){
        if(!clip.equals(next)){from=last==null?null:last.clone();changed=now;clip=next;}
        var pose=mesh.sample(next,seconds,loop);
        if(from!=null){float blend=(float)((now-changed)/.18);if(blend<1)pose=CosmeticMesh.interpolate(from,0,pose,0,blend,pose.length);else from=null;}
        last=pose;return pose;
    }
}
