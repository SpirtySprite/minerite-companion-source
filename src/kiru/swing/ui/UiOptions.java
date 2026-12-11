package kiru.swing.ui;

import java.util.LinkedHashMap;
import java.util.Map;


public final class UiOptions {
    public enum Theme { OBSIDIAN, GRAPHITE, MIDNIGHT, PAPER, SLATE, AMETHYST, MOCHA, FOREST, ROSE, ABYSS, VECTOR }
    public enum Layout { STANDARD, COMPACT, FOCUS, LIST, GALLERY, INSPECTOR, RAIL, WIDE }
    public enum ScaleMode { ADAPTIVE, FIXED, MINECRAFT; public String label(){return switch(this){case ADAPTIVE->"Automatique";case FIXED->"Pixels fixes";case MINECRAFT->"Échelle Minecraft";};} }
    public double menuScale=1,hudScale=1;
    public ScaleMode menuScaling=ScaleMode.ADAPTIVE,hudScaling=ScaleMode.MINECRAFT;
    public enum Motion { FADE, GLIDE, ZOOM }
    public static UiOptions current=new UiOptions();
    public Theme theme=Theme.VECTOR;
    public int designRevision;
    public Theme previousTheme;
    public String previousAccent;
    public Layout layout=Layout.STANDARD;
    public SurfaceStyle cardStyle=SurfaceStyle.SOLID;
    public String accent=ClientSkin.hex(ClientSkin.ACCENT);
    public int radius=ClientSkin.RADIUS;
    public Motion motion=Motion.FADE;
    public int openMillis=170,closeMillis=120,switchMillis=150,controlMillis=120;
    public boolean menuAnimations=true,controlAnimations=true;
    public boolean smoothScrolling=true,hudResize=true,styledTooltips=true,softSurfaces=true;
    public int scrollMillis=180;
    public double opacity=1,dim=.65;
    public boolean webUi=true;
    public boolean webHud=true;
    public boolean animations=true,descriptions=true,icons=true,highContrast,smoothText=true;
    public Map<String,ModuleView> modules=new LinkedHashMap<>();
    public static final class ModuleView {
        public String alias="",accent="";
        public SurfaceStyle style=SurfaceStyle.INHERIT;
        public boolean favourite,icon=true,description=true;
        public void sanitize(){if(style==null)style=SurfaceStyle.INHERIT;alias=alias==null?"":alias.strip();if(alias.length()>48)alias=alias.substring(0,48);accent=accent==null||accent.isBlank()?"":hex(accent,ClientSkin.hex(ClientSkin.ACCENT));}
    }
    public ModuleView module(String id){return modules.computeIfAbsent(id,key->new ModuleView());}
    public SurfaceStyle cardStyle(String id){var style=module(id).style;return style==null||style==SurfaceStyle.INHERIT?cardStyle:style;}
    public void sanitize(){
        menuScale=Math.clamp(Double.isFinite(menuScale)?menuScale:1,.6,1.5);hudScale=Math.clamp(Double.isFinite(hudScale)?hudScale:1,.5,1.5);
        if(menuScaling==null)menuScaling=ScaleMode.ADAPTIVE;if(hudScaling==null)hudScaling=ScaleMode.MINECRAFT;
        if(motion==null)motion=Motion.FADE;
        scrollMillis=Math.clamp(scrollMillis,60,350);
        openMillis=Math.clamp(openMillis,60,400);closeMillis=Math.clamp(closeMillis,60,300);switchMillis=Math.clamp(switchMillis,60,350);controlMillis=Math.clamp(controlMillis,60,250);
        if(theme==null)theme=Theme.VECTOR;if(layout==null)layout=Layout.STANDARD;
        if(cardStyle==null||cardStyle==SurfaceStyle.INHERIT)cardStyle=SurfaceStyle.SOLID;
        accent=hex(accent,ClientSkin.hex(ClientSkin.ACCENT));radius=Math.clamp(radius,0,12);
        opacity=Math.clamp(Double.isFinite(opacity)?opacity:1,.15,1);dim=Math.clamp(Double.isFinite(dim)?dim:.65,0,1);
        if(modules==null)modules=new LinkedHashMap<>();modules.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null);modules.values().forEach(ModuleView::sanitize);
    }
    public static String hex(String value,String fallback){String text=value==null?"":value.strip().replaceFirst("^#","");return text.matches("[0-9a-fA-F]{6}")?text.toUpperCase(java.util.Locale.ROOT):fallback;}
    public int accentColor(){return 0xFF000000|Integer.parseInt(accent,16);}
    public boolean light(){return theme==Theme.PAPER;}
    public int text(){return light()?0xFF20242B:ClientSkin.TEXT;}
    public int muted(){return light()?(highContrast?0xFF454A52:0xFF606772):(highContrast?0xFFCDD0D7:ClientSkin.MUTED);}
    public int line(){return light()?(highContrast?0xFF8C929C:0xFFCACED5):(highContrast?0xFF717783:ClientSkin.LINE);}
    public int tint(int color){
        if((color&0xFFFFFF)==(text()&0xFFFFFF)||(color&0xFFFFFF)==(muted()&0xFFFFFF)||(color&0xFFFFFF)==(line()&0xFFFFFF)||(color&0xFFFFFF)==(accentColor()&0xFFFFFF))return color;
        int alpha=color>>>24,r=color>>16&255,g=color>>8&255,b=color&255;
        boolean skinSurface=(color&0xffffff)==(ClientSkin.CANVAS&0xffffff)||(color&0xffffff)==(ClientSkin.PANEL&0xffffff)||(color&0xffffff)==(ClientSkin.RAISED&0xffffff);
        if(theme==Theme.VECTOR||!skinSurface&&(theme==Theme.OBSIDIAN||Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>28||r+g+b==0))return color;
        int l=(r+g+b)/3;
        if(theme==Theme.PAPER){int v=Math.clamp(255-(int)(l*.85),24,250);return alpha<<24|v<<16|v<<8|v;}
        if(l>175)return color;
        int base=switch(theme){case GRAPHITE->0x101012;case MIDNIGHT->0x00040E;case SLATE->0x070E16;case AMETHYST->0x0F0617;case MOCHA->0x130B05;case FOREST->0x030F0B;case ROSE->0x15080E;case ABYSS->0x000004;default->0;};
        int lift=theme==Theme.ABYSS?(int)(l*.55):l;
        r=Math.clamp(lift+(base>>16&255),0,255);g=Math.clamp(lift+(base>>8&255),0,255);b=Math.clamp(lift+(base&255),0,255);
        return alpha<<24|r<<16|g<<8|b;
    }
    public String themeName(){return switch(theme){case VECTOR->"Vector · couleurs";case OBSIDIAN->"Obsidienne";case GRAPHITE->"Graphite";case MIDNIGHT->"Minuit";case PAPER->"Clair";case SLATE->"Ardoise";case AMETHYST->"Améthyste";case MOCHA->"Moka";case FOREST->"Forêt";case ROSE->"Rose noire";case ABYSS->"Abysses";};}
    public String defaultAccent(){return switch(theme){case GRAPHITE->"D4D4D4";case VECTOR,OBSIDIAN->ClientSkin.hex(ClientSkin.ACCENT);case MIDNIGHT->"92AEDE";case PAPER->"475569";case SLATE->"91ACBC";case AMETHYST->"B9A1D8";case MOCHA->"D4B28C";case FOREST->"9DC6B2";case ROSE->"D7A3B4";case ABYSS->"A6ADB9";};}
    public String layoutName(){return layoutName(layout);}
    public static String layoutName(Layout layout){return switch(layout){case STANDARD->"Index des modules";case COMPACT->"Compacte";case FOCUS->"Centrée";case LIST->"Liste";case GALLERY->"Galerie";case INSPECTOR->"Avec inspecteur";case RAIL->"Rail d’icônes";case WIDE->"Panoramique";};}
    public static String layoutHelp(Layout layout){return switch(layout){case STANDARD->"Liste pleine largeur et catégories en haut";case COMPACT->"Plus de cartes dans le même espace";case FOCUS->"Une colonne et navigation réduite";case LIST->"Grandes lignes pour lire les descriptions";case GALLERY->"Icônes agrandies et cartes plus hautes";case INSPECTOR->"Réglages visibles à droite de la grille";case RAIL->"Catégories sous forme d’icônes";case WIDE->"Grille large sans barre latérale";};}
}
