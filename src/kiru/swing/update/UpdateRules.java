package kiru.swing.update;

import com.google.gson.*;
import java.math.BigInteger;
import java.net.URI;
import java.util.*;

public final class UpdateRules {
    public static final String REPOSITORY="SpirtySprite/minerite-companion";
    public static final String MOD_ID="minerite_companion",LEGACY_MOD_ID="kiru_pickaxe_swing",MINECRAFT=kiru.swing.MinecraftTarget.VERSION;
    public static final long MAX_SIZE=64L*1024*1024;
    public record Candidate(String version,URI url,String sha256,long size){}
    public static boolean companionId(String id){return MOD_ID.equals(id)||LEGACY_MOD_ID.equals(id);}
    public static String releasePath(boolean previews){return previews?"/releases?per_page=20":"/releases/latest";}
    public static boolean version(String value){return value!=null&&value.matches("(?:0|[1-9][0-9]*)\\.(?:0|[1-9][0-9]*)\\.(?:0|[1-9][0-9]*)(?:-[0-9A-Za-z]+(?:[.-][0-9A-Za-z]+)*)?");}
    public static int compare(String a,String b){
        if(!version(a)||!version(b))throw new IllegalArgumentException("Invalid version");
        a=ordering(a);b=ordering(b);
        String[] ap=a.split("-",2),bp=b.split("-",2),an=ap[0].split("\\."),bn=bp[0].split("\\.");
        for(int i=0;i<3;i++){int c=new BigInteger(an[i]).compareTo(new BigInteger(bn[i]));if(c!=0)return c;}
        if(ap.length==1||bp.length==1)return Integer.compare(bp.length,ap.length);
        String[] ar=ap[1].split("\\."),br=bp[1].split("\\.");
        for(int i=0;i<Math.min(ar.length,br.length);i++){
            boolean ai=ar[i].matches("[0-9]+"),bi=br[i].matches("[0-9]+");
            int c=ai&&bi?new BigInteger(ar[i]).compareTo(new BigInteger(br[i])):ai!=bi?(ai?-1:1):ar[i].compareTo(br[i]);if(c!=0)return c;
        }
        return Integer.compare(ar.length,br.length);
    }
    public static boolean preview(String version){return version.contains("-")&&!version.matches("[0-9]+\\.[0-9]+\\.[0-9]+-(?:minor|major)-stable");}
    private static String ordering(String version){return version.replaceFirst("-(?:minor|major)-stable$", "").replaceFirst("-(?:minor|major)-beta\\.", "-beta.");}
    public static String filename(String version){if(!version(version))throw new IllegalArgumentException("Invalid version");return "minerite-companion-"+version+"+"+MINECRAFT+".jar";}
    public static boolean assetUrl(URI uri,String version){return uri!=null&&"https".equals(uri.getScheme())&&"github.com".equals(uri.getHost())&&uri.getPort()==-1&&uri.getUserInfo()==null&&uri.getQuery()==null&&uri.getFragment()==null&&uri.getPath().equals("/"+REPOSITORY+"/releases/download/v"+version+"/"+filename(version));}
    public static boolean redirect(URI uri){return uri!=null&&"https".equals(uri.getScheme())&&uri.getUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443)&&Set.of("github.com","release-assets.githubusercontent.com","objects.githubusercontent.com").contains(uri.getHost());}
    public static Candidate select(JsonArray releases,String current,boolean previews){
        Candidate best=null;if(!version(current))return null;
        for(var element:releases){try{
            var release=element.getAsJsonObject();if(release.get("draft").getAsBoolean())continue;
            String tag=release.get("tag_name").getAsString();if(!tag.startsWith("v"))continue;String v=tag.substring(1);
            if(!version(v)||compare(v,current)<=0||(!previews&&(release.get("prerelease").getAsBoolean()||preview(v))))continue;
            for(var asset:release.getAsJsonArray("assets")){
                var a=asset.getAsJsonObject();if(!filename(v).equals(a.get("name").getAsString()))continue;
                long size=a.get("size").getAsLong();String digest=a.get("digest").getAsString();URI uri=URI.create(a.get("browser_download_url").getAsString());
                if(size<1||size>MAX_SIZE||!digest.matches("sha256:[0-9a-fA-F]{64}")||!assetUrl(uri,v))continue;
                if(best==null||compare(v,best.version)>0)best=new Candidate(v,uri,digest.substring(7).toLowerCase(Locale.ROOT),size);
            }
        }catch(RuntimeException ignored){}}
        return best;
    }
    private UpdateRules(){}
}
