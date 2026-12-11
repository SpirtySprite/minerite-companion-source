package kiru.swing.hud;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.EnumMap;

/** Bounded, immutable panel snapshots; neither input handling nor rendering lives here. */
public final class HudEditHistory {
    public record Panel(boolean visible,boolean positioned,double x,double y,double scale,double opacity,
            boolean background,boolean border,boolean rounded,kiru.swing.ui.SurfaceStyle style) {
        public static Panel read(PanelLayout p){return new Panel(p.visible,p.positioned,p.x,p.y,p.scale,p.opacity,p.background,p.border,p.rounded,p.style);}
        public void apply(PanelLayout p){p.visible=visible;p.positioned=positioned;p.x=x;p.y=y;p.scale=scale;p.opacity=opacity;p.background=background;p.border=border;p.rounded=rounded;p.style=style;}
    }
    public record Snapshot(Map<HudLayout.Widget,Panel> panels,int rows){public Snapshot{panels=Map.copyOf(panels);}}
    private final ArrayDeque<Snapshot> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    public static Snapshot capture(){var panels=new EnumMap<HudLayout.Widget,Panel>(HudLayout.Widget.class);for(var id:HudLayout.Widget.values())panels.put(id,Panel.read(HudLayout.panel(id)));return new Snapshot(panels,HudLayout.settings.dropRows);}
    public static void restore(Snapshot state){state.panels.forEach((id,panel)->panel.apply(HudLayout.panel(id)));HudLayout.settings.dropRows=state.rows;HudLayout.save();}
    public void remember(Snapshot before,Snapshot after){if(before.equals(after))return;undo.addLast(before);while(undo.size()>32)undo.removeFirst();redo.clear();}
    public boolean canUndo(){return !undo.isEmpty();}
    public boolean canRedo(){return !redo.isEmpty();}
    public Snapshot undo(Snapshot current){if(!canUndo())return current;redo.addLast(current);return undo.removeLast();}
    public Snapshot redo(Snapshot current){if(!canRedo())return current;undo.addLast(current);return redo.removeLast();}
}
