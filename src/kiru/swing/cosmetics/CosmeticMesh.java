package kiru.swing.cosmetics;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class CosmeticMesh {
    record Part(int node,float[] vertices,int[] indices){}
    record Clip(float duration,int frames,float[] transforms){}
    final int[] parents;
    final int[] order;
    final float[] rest;
    final List<Part> parts;
    final Map<String,Clip> clips;

    private CosmeticMesh(int[] parents,float[] rest,List<Part> parts,Map<String,Clip> clips)throws IOException{
        this.parents=parents;this.rest=rest;this.parts=List.copyOf(parts);this.clips=Map.copyOf(clips);
        var ordered=new ArrayList<Integer>();var visited=new byte[parents.length];
        for(int i=0;i<parents.length;i++)visit(i,parents,visited,ordered);
        order=ordered.stream().mapToInt(Integer::intValue).toArray();
    }
    private static void visit(int node,int[] parents,byte[] visited,List<Integer> order)throws IOException{
        if(visited[node]==2)return;
        if(visited[node]==1)throw new IOException("Cyclic cosmetic hierarchy");
        visited[node]=1;
        if(parents[node]>=0)visit(parents[node],parents,visited,order);
        visited[node]=2;order.add(node);
    }
    public static CosmeticMesh read(InputStream input)throws IOException{
        if(input==null)throw new IOException("Cosmetic resource missing");
        try(var in=new DataInputStream(input)){
            if(in.readInt()!=0x4d434f53||in.readInt()!=1)throw new IOException("Unsupported cosmetic mesh");
            int count=count(in,1,128);int[] parents=new int[count];float[] rest=new float[count*10];
            for(int i=0;i<count;i++){
                parents[i]=in.readInt();
                if(parents[i]<-1||parents[i]>=count||parents[i]==i)throw new IOException("Invalid cosmetic parent");
                readFloats(in,rest,i*10,10);validateTransform(rest,i*10);
            }
            int partCount=count(in,1,128),totalVertices=0;var parts=new ArrayList<Part>();
            for(int i=0;i<partCount;i++){
                int node=count(in,0,count-1),vertices=count(in,3,100_000);totalVertices+=vertices;
                if(totalVertices>200_000)throw new IOException("Cosmetic mesh exceeds vertex limit");
                float[] data=new float[vertices*8];readFloats(in,data,0,data.length);
                for(int v=0;v<vertices;v++)for(int axis=6;axis<8;axis++)if(data[v*8+axis]<0||data[v*8+axis]>1)throw new IOException("Invalid cosmetic UV");
                int indexCount=count(in,3,600_000);
                if(indexCount%3!=0)throw new IOException("Invalid cosmetic triangle list");
                int[] indices=new int[indexCount];for(int j=0;j<indexCount;j++)indices[j]=count(in,0,vertices-1);
                parts.add(new Part(node,data,indices));
            }
            int clipCount=count(in,1,32);var clips=new LinkedHashMap<String,Clip>();
            for(int i=0;i<clipCount;i++){
                String name=in.readUTF();float duration=in.readFloat();
                if(name.length()>80||!Float.isFinite(duration)||duration<=0||duration>120)throw new IOException("Invalid cosmetic clip");
                int frames=count(in,2,3601);long values=(long)frames*count*10;
                if(values>4_000_000)throw new IOException("Cosmetic clip exceeds frame limit");
                float[] data=new float[(int)values];readFloats(in,data,0,data.length);
                for(int j=0;j<data.length;j+=10)validateTransform(data,j);
                if(clips.put(name,new Clip(duration,frames,data))!=null)throw new IOException("Duplicate cosmetic clip");
            }
            if(in.read()!=-1)throw new IOException("Trailing cosmetic data");
            return new CosmeticMesh(parents,rest,parts,clips);
        }
    }
    private static int count(DataInputStream in,int min,int max)throws IOException{
        int value=in.readInt();if(value<min||value>max)throw new IOException("Invalid cosmetic count");return value;
    }
    private static void readFloats(DataInputStream in,float[] out,int offset,int count)throws IOException{
        for(int i=offset;i<offset+count;i++){out[i]=in.readFloat();if(!Float.isFinite(out[i]))throw new IOException("Non-finite cosmetic value");}
    }
    private static void validateTransform(float[] values,int offset)throws IOException{
        float norm=0;for(int i=3;i<7;i++)norm+=values[offset+i]*values[offset+i];
        if(Math.abs(norm-1)>.01)throw new IOException("Invalid cosmetic rotation");
        for(int i=7;i<10;i++)if(values[offset+i]<=0||values[offset+i]>10)throw new IOException("Invalid cosmetic scale");
    }
    public float duration(String name){var clip=clips.get(name);return clip==null?0:clip.duration;}
    public void submit(float[] transforms,com.mojang.blaze3d.vertex.PoseStack poses,net.minecraft.client.renderer.SubmitNodeCollector collector,net.minecraft.resources.Identifier texture,int light,int overlay,boolean reverse){
        var matrices=matrices(transforms);var normals=new org.joml.Matrix3f[matrices.length];
        for(int i=0;i<matrices.length;i++)normals[i]=new org.joml.Matrix3f(matrices[i]).invert().transpose();
        collector.order(0).submitCustomGeometry(poses,net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutCull(texture),(pose,vertices)->{
            var position=new org.joml.Vector3f();var normal=new org.joml.Vector3f();
            for(var part:parts){
                var matrix=matrices[part.node()];var normalMatrix=normals[part.node()];
                for(int i=0;i<part.indices().length;i+=3){
                    vertex(part,part.indices()[i+(reverse?2:0)],matrix,normalMatrix,position,normal,pose,vertices,light,overlay);
                    vertex(part,part.indices()[i+1],matrix,normalMatrix,position,normal,pose,vertices,light,overlay);
                    vertex(part,part.indices()[i+(reverse?0:2)],matrix,normalMatrix,position,normal,pose,vertices,light,overlay);
                    vertex(part,part.indices()[i+(reverse?0:2)],matrix,normalMatrix,position,normal,pose,vertices,light,overlay);
                }
            }
        });
    }
    private static void vertex(Part part,int index,Matrix4f matrix,org.joml.Matrix3f normalMatrix,org.joml.Vector3f position,org.joml.Vector3f normal,com.mojang.blaze3d.vertex.PoseStack.Pose pose,com.mojang.blaze3d.vertex.VertexConsumer vertices,int light,int overlay){
        int i=index*8;float[] data=part.vertices();
        matrix.transformPosition(position.set(data[i],data[i+1],data[i+2]));
        normalMatrix.transform(normal.set(data[i+3],data[i+4],data[i+5])).normalize();
        vertices.addVertex(pose,position).setColor(-1).setUv(data[i+6],data[i+7]).setOverlay(overlay).setLight(light).setNormal(pose,normal);
    }
    public float[] sample(String name,double seconds,boolean loop){
        var clip=clips.get(name);if(clip==null)return rest.clone();
        double time=Double.isFinite(seconds)?Math.max(0,seconds):0;
        float position=(float)((loop?time%clip.duration:Math.min(time,clip.duration))/clip.duration*(clip.frames-1));
        int first=Math.min(clip.frames-1,(int)position),next=Math.min(clip.frames-1,first+1),stride=rest.length;
        return interpolate(clip.transforms,first*stride,clip.transforms,next*stride,position-first,stride);
    }
    static float[] interpolate(float[] a,int ao,float[] b,int bo,float blend,int length){
        float t=Math.clamp(blend,0,1);float[] result=new float[length];
        var qa=new Quaternionf();var qb=new Quaternionf();
        for(int i=0;i<length;i+=10){
            for(int j=0;j<10;j++)result[i+j]=a[ao+i+j]+(b[bo+i+j]-a[ao+i+j])*t;
            qa.set(a[ao+i+3],a[ao+i+4],a[ao+i+5],a[ao+i+6]);
            qb.set(b[bo+i+3],b[bo+i+4],b[bo+i+5],b[bo+i+6]);qa.slerp(qb,t).normalize();
            result[i+3]=qa.x;result[i+4]=qa.y;result[i+5]=qa.z;result[i+6]=qa.w;
        }
        return result;
    }
    Matrix4f[] matrices(float[] transforms){
        Matrix4f[] matrices=new Matrix4f[parents.length];
        var rotation=new Quaternionf();
        for(int node:order){
            int i=node*10;rotation.set(transforms[i+3],transforms[i+4],transforms[i+5],transforms[i+6]);
            var matrix=new Matrix4f().translationRotateScale(transforms[i],transforms[i+1],transforms[i+2],rotation.x,rotation.y,rotation.z,rotation.w,transforms[i+7],transforms[i+8],transforms[i+9]);
            matrices[node]=parents[node]<0?matrix:new Matrix4f(matrices[parents[node]]).mul(matrix);
        }
        return matrices;
    }
}
