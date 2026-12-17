package kiru.swing.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.util.Random;
import kiru.swing.hud.HudLayout.Widget;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.SurfaceStyle;
import kiru.swing.ui.UiOptions;

public final class HudDocumentChecks {
    public static void main(String[] args) {
        menu();
        var ui = UiOptions.current;
        var doc = new HudDocument();
        for (int i=0; i<128; i++) {
            ui.theme = UiOptions.Theme.values()[i % UiOptions.Theme.values().length];
            ui.accent = (i&1)==0 ? "11FF33" : "00008A";
            ui.animations = (i&2)!=0;
            ui.highContrast = (i&4)!=0;
            ui.radius = i%17;
            var widgets = Widget.values();
            var expected = WebUi.chrome();
            var array = new JsonArray();
            String previous = null;
            for (int pass=0; pass<2; pass++) {
                doc.begin();
                for (int j=0; j<i%(widgets.length+1); j++) {
                    var id = widgets[(j+i)%widgets.length];
                    var style = (i+j)%3==0 ? SurfaceStyle.TEXT : SurfaceStyle.SOLID;
                    String html = "<i>\\ \"Été\" <br>\n雪 🧊</i>" + j + ((j==1)?i:0);
                    int x=j*10, y=i+j;
                    double opacity=(j+1)/15.0;
                    boolean background=(i&1)==0, border=(i&2)==0, rounded=(i&8)==0;
                    doc.panel(id,x,y,98,25,html,style,background,opacity,border,rounded);
                    if (pass==0) array.add(WebUi.object("id",id.name(),"x",x,"y",y,"w",98,"h",25,"html",html,
                        "accent",ModuleIdentity.hex(ModuleIdentity.widgetId(id)),"style",style.name(),"background",background,
                        "opacity",opacity,"border",border,"rounded",rounded));
                }
                String actual=doc.finish();
                if (pass==0) {
                    expected.add("panels",array);
                    expected.addProperty("motion",ui.animations);
                    if (!actual.equals(expected.toString()) || !JsonParser.parseString(actual).equals(expected))
                        throw new AssertionError("HUD payload mismatch at frame " + i);
                    previous=actual;
                } else if (previous!=actual) throw new AssertionError("Rebuilt unchanged document");
            }
            if (i%37==0) doc.clear();
        }
        var rng=new Random(204);
        for (int width:new int[]{1,17,257,640,1280,1920,4096}) {
            for (boolean premultiplied:new boolean[]{false,true}) {
                int[] raw=rng.ints(width+4).toArray();
                int[] result=raw.clone();
                UltralightView.convertRow(result,width,premultiplied);
                for (int i=0;i<raw.length;i++) {
                    int color=raw[i],alpha=color>>>24;
                    int converted=color & 0xFF000000;
                    for (int part=0;part<3;part++) {
                        int channel=(color>>>(8*part)) & 255;
                        if (!premultiplied) channel=alpha==0?0:Math.min(255,channel*255/alpha);
                        converted|=channel<<(16-8*part);
                    }
                    if (result[i]!=(i<width?converted:raw[i])) throw new AssertionError("Pixel "+i+"/"+width);
                }
            }
        }
        System.out.println("HUD_DOCUMENT_CHECKS_PASSED menu placeholders, theme, ordering, resize, escaping, panel removal and both alpha modes");
    }

    private static void menu() {
        String page="<style>{{CSS}}</style>🧊<script>{{SCRIPT}}</script>";
        String css="a{src:{{FONT}}} b{logo:{{LOGO}}} c{src:{{SUMMIT}}} d{logo:{{LOGO}}}";
        String js="window.text='{{LOGO}} $1 雪';";
        String font="Q+/=".repeat(65536), summit="A+".repeat(524288), logo="Vector";
        String expected=page.replace("{{CSS}}",css).replace("{{FONT}}",font)
            .replace("{{SUMMIT}}",summit).replace("{{LOGO}}",logo).replace("{{SCRIPT}}",js);
        if(!MenuDocument.assemble(page,css,js,font,summit,logo).equals(expected))
            throw new AssertionError("Invalid menu document");
        for(String invalid:new String[]{"","{{SCRIPT}}","{{CSS}}","{{SCRIPT}}{{CSS}}"}) {
            try {
                MenuDocument.assemble(invalid,css,js,font,summit,logo);
                throw new AssertionError("Broken template accepted");
            } catch(IllegalArgumentException expectedError) { /* Validated before allocating asset storage. */ }
        }
    }
}
