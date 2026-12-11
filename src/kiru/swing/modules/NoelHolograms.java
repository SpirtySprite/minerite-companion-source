package kiru.swing.modules;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Pure text/position matching, shared by armor stand and text display holograms. */
public final class NoelHolograms {
    private static final Pattern DAY = Pattern.compile("(?iu)^[\\p{P}\\p{S}\\p{Co}\\s]*(?:jour|day)\\s*(?:n[°ºo]\\s*|#\\s*)?(\\d{1,2})[\\p{P}\\p{S}\\p{Co}\\s]*$");
    public record Line(String text, double x, double y, double z) {}
    public record Found(int day, String code, double x, double y, double z) {}
    public static String clean(String text) {
        return Normalizer.normalize(text,Normalizer.Form.NFKC)
            .replaceAll("§[0-9a-fk-orxA-FK-ORX]", "")
            .replaceAll("\\p{Cf}", "").replace('\u00a0',' ').strip();
    }
    public static int day(String text) {
        var match=DAY.matcher(clean(text));
        if(!match.matches())return 0;
        int day=Integer.parseInt(match.group(1));
        return day>=1&&day<=24?day:0;
    }
    public static String codeText(String text) {
        return clean(text).replaceFirst("(?iu)^code\\s*[:=]\\s*", "");
    }
    private static List<String> parts(String text){
        return clean(text).lines().map(String::strip).filter(part->!part.isEmpty()).toList();
    }
    public static List<Found> headers(List<Line> lines){
        var result=new ArrayList<Found>();
        for(var line:lines){
            var parts=parts(line.text());
            if(!parts.isEmpty()&&day(parts.getFirst())!=0)
                result.add(new Found(day(parts.getFirst()),"",line.x(),line.y(),line.z()));
        }
        return List.copyOf(result);
    }
    public static boolean code(String text) {
        return !text.isBlank()&&text.length()<=64&&day(text)==0
            &&text.matches("[\\p{L}\\p{N}][\\p{L}\\p{N}_ '\u2019-]*");
    }
    public static List<Found> detect(List<Line> lines) {
        var found=new ArrayList<Found>();
        var headers=lines.stream().filter(line->day(line.text())!=0).toList();
        for(var line:lines){
            var parts=parts(line.text());
            if(parts.isEmpty())continue;
            int day=day(parts.getFirst());
            if(day==0)continue;
            if(parts.size()==2&&code(codeText(parts.get(1)))){
                found.add(new Found(day,codeText(parts.get(1)),line.x(),line.y(),line.z()));continue;
            }
            if(parts.size()!=1)continue;
            Line nearest=null;double best=Double.POSITIVE_INFINITY;boolean ambiguous=false;
            for(var candidate:lines){
                double dx=candidate.x()-line.x(),dz=candidate.z()-line.z(),dy=line.y()-candidate.y();
                if(dy<=.02||dy>1.25||dx*dx+dz*dz>.16||!code(codeText(candidate.text())))continue;
                // A code must belong to this header, not to another closer day column.
                double score=dx*dx+dz*dz+dy*dy;
                boolean owned=true;
                for(var other:headers){
                    if(other==line)continue;
                    double ox=candidate.x()-other.x(),oz=candidate.z()-other.z(),oy=other.y()-candidate.y();
                    if(oy>.02&&oy<=1.25&&ox*ox+oz*oz<=.16&&ox*ox+oz*oz+oy*oy<=score+.0001){owned=false;break;}
                }
                if(!owned)continue;
                if(Math.abs(score-best)<.0001){ambiguous=true;}
                else if(score<best){nearest=candidate;best=score;ambiguous=false;}
            }
            if(nearest!=null&&!ambiguous)found.add(new Found(day,codeText(nearest.text()),line.x(),line.y(),line.z()));
        }
        return List.copyOf(found);
    }
    private NoelHolograms(){}
}
