package kiru.swing.modules;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ShortcutIndex.Entry;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.ListScroll;
import kiru.swing.ui.ModuleIdentity;
import kiru.swing.ui.WidgetViewport;
import kiru.swing.web.WebCollection;
import kiru.swing.web.WebUi;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class KeybindScreen extends Screen implements WebUi.InputHost {
    private enum Filter {
        ALL("Tous"), CONFLICT("Partagées"), UNBOUND("Sans touche");
        final String label;
        Filter(String label) { this.label = label; }
    }

    private final Screen parent;
    private Filter filter = Filter.ALL;
    private String selected = Perspective.NAME;
    private String query = "", message = "";
    private ShortcutIndex index;
    private List<Entry> shown = List.of();
    private Entry active;
    private KeyMapping capture;
    private InputConstants.Key proposal;
    private boolean confirmingReset, showPad;
    private JsonObject cachedModel;

    // The fallback shares selection, search, capture and persistence with the web workspace.
    private final ListScroll scroll = new ListScroll();
    private final WidgetViewport viewport = new WidgetViewport();
    private final EnumMap<Filter,ListScroll.Position> places = new EnumMap<>(Filter.class);
    private final List<AbstractWidget> tools = new ArrayList<>();
    private ListScroll.Position restore;
    private int x,y,w,h,split,top,listHeight,page;
    private EditBox search;
    private static final int ROW = 31;

    public KeybindScreen() { this(null); }
    public KeybindScreen(Screen parent) {
        super(Component.literal("Raccourcis"));
        this.parent = parent;
    }
    public KeybindScreen(Screen parent, String bindingName) {
        this(parent);
        selected = bindingName;
        query = Component.translatable(bindingName).getString();
    }

    @Override protected void init() {
        index = new ShortcutIndex(minecraft.options.keyMappings);
        cachedModel = null;
        search = null;
        tools.clear();
        viewport.clear();
        refilter();
        WebUi.attach(this,this::webModel,this::webAction);
        if (!WebUi.active(this)) initNative();
    }

    private void refilter() {
        String[] terms = ModuleCatalog.normalize(query).split("\\s+");
        shown = index.entries().stream().filter(entry -> {
            if (filter==Filter.CONFLICT && !entry.shared() || filter==Filter.UNBOUND && !entry.unbound()) return false;
            for (var term : terms) if (!entry.searchable().contains(term)) return false;
            return true;
        }).toList();
        var old = active;
        active = shown.stream().filter(e -> e.id().equals(selected)).findFirst().orElse(shown.isEmpty()?null:shown.getFirst());
        if (active!=null && active!=old) showPad=ShortcutLayout.pad(active.mapping().saveString());
    }

    private void cancelPending() {
        proposal = null;
        confirmingReset = false;
        capture = null;
    }

    private void refresh(String status) {
        message = status;
        cachedModel = null;
        refilter();
        WebUi.invalidate(this);
        if (search!=null) buildNativeRows();
    }

    private void browse(Filter next, String text) {
        if (filter==next && query.equals(text)) return;
        if (query.isBlank()) places.put(filter,scroll.position());
        filter = next;
        query = text;
        page = 0;
        restore = text.isBlank()?places.get(filter):null;
        scroll.reset();
        cancelPending();
        refresh("");
    }

    private void select(Entry entry, boolean listen) {
        if (entry == null || !shown.contains(entry)) return;
        cancelPending();
        selected = entry.id();
        if (listen) {
            capture = entry.mapping();
            if (search!=null) search.setFocused(false);
            if (WebUi.active(this)) WebUi.blurControl(this);
        }
        refresh("");
    }

    private void save(String status) {
        KeyMapping.resetMapping();
        minecraft.options.save();
        cancelPending();
        index = new ShortcutIndex(minecraft.options.keyMappings);
        refresh(status);
    }

    private void assign(Entry entry, InputConstants.Key key) {
        if (entry==null || key==null) return;
        selected = entry.id();
        if (entry.mapping().saveString().equals(key.getName())) {
            cancelPending();
            refresh("");
            return;
        }
        entry.mapping().setKey(key);
        save(entry.action().label() + " · " + ShortcutIndex.label(key));
    }

    private void captured(InputConstants.Key key) {
        var entry = index.find(capture.getName());
        if (!key.equals(InputConstants.UNKNOWN) && !entry.mapping().saveString().equals(key.getName())
                && !index.conflicts(entry.mapping(),key.getName()).isEmpty()) {
            // A physical key can be outside the displayed keyboard, including a scan code.
            capture = null;
            proposal = key;
            showPad = ShortcutLayout.pad(key.getName());
            refresh("");
        } else {
            assign(entry,key);
        }
    }

    private void resetAll() {
        if (!confirmingReset) {
            cancelPending();
            confirmingReset = true;
            refresh("Rétablir les raccourcis du client ?");
            return;
        }
        for (var entry : index.entries()) entry.mapping().setKey(entry.mapping().getDefaultKey());
        save("Raccourcis rétablis");
    }

    private boolean escapePending() {
        if (capture==null && proposal==null && !confirmingReset) return false;
        cancelPending();
        refresh("Modification annulée");
        return true;
    }

    private boolean handleKey(KeyEvent event) {
        if (event.isEscape() && escapePending()) return true;
        if (capture != null) {
            boolean clear = event.key()==InputConstants.KEY_DELETE || event.key()==InputConstants.KEY_BACKSPACE;
            captured(clear ? InputConstants.UNKNOWN : InputConstants.getKey(event));
            return true;
        }
        return false;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (handleKey(event)) return true;
        if (event.isEscape() && search!=null && search.isFocused() && !query.isEmpty()) { search.setValue(""); return true; }
        return kiru.swing.ui.NativeSearch.shortcut(this,event,search) || super.keyPressed(event);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
        if (captureMouse(event.button())) return true;
        return viewport.click(event,()->super.mouseClicked(event,twice));
    }

    private boolean captureMouse(int button) {
        if (capture==null) return false;
        captured(InputConstants.Type.MOUSE.getOrCreate(button));
        return true;
    }

    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if (capture!=null) return true;
        if (mx<x+9 || mx>=x+split || my<top || my>=top+listHeight) return false;
        page=scroll.wheel(dy);
        return true;
    }

    @Override public void onClose() {
        cancelPending();
        minecraft.gui.setScreen(parent==null ? new HubScreen() : parent);
    }
    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean webModelUnchanged() { return cachedModel!=null; }
    @Override public boolean webKey(KeyEvent event,boolean down) {
        return down ? handleKey(event) : capture!=null;
    }
    @Override public boolean webMouse(int type,double x,double y,int button) {
        return type==1 && captureMouse(button);
    }
    @Override public boolean webCharacter(net.minecraft.client.input.CharacterEvent event) { return capture!=null; }
    @Override public boolean webWheel(double x,double y,double dx,double dy) { return capture!=null; }

    private JsonObject webModel() {
        if (cachedModel!=null) return cachedModel;
        var model = WebCollection.page("Raccourcis","",query);
        model.addProperty("presentation","keybindings");
        model.addProperty("filter",filter.name());
        model.addProperty("selected",active==null?"":active.id());
        model.addProperty("capture",capture==null?"":index.find(capture.getName()).action().label());
        model.addProperty("status",message);
        model.addProperty("confirmReset",confirmingReset);
        model.addProperty("changed",index.changed());
        model.addProperty("showPad",showPad);
        model.add("keyboard",index.board(showPad));
        if (proposal!=null && active!=null) {
            String code = proposal.getName();
            String name = ShortcutIndex.label(proposal);
            if (active.id().equals(kiru.swing.ui.ShulkerBinding.NAME) && code.equals("key.keyboard.left.control"))
                name = "Ctrl gauche ou droit";
            model.add("proposal",WebUi.object("code",code,"label",name,"clashes",index.conflicts(active.mapping(),code)));
        }
        for (var e : shown) model.getAsJsonArray("entries").add(e.web(e.mapping()==capture));
        for (var tab : Filter.values()) {
            int n=switch(tab) { case ALL -> index.entries().size(); case CONFLICT -> index.shared(); case UNBOUND -> index.unbound(); };
            WebCollection.nav(model,"filter:"+tab.name(),tab.label+" · "+n,tab==filter);
        }
        return cachedModel=model;
    }

    private void webAction(String id,String value) {
        if (capture != null) return;
        switch (id) {
            case "back" -> { if (!escapePending()) onClose(); }
            case "client:modules" -> minecraft.gui.setScreen(parent instanceof HubScreen ? parent : new HubScreen());
            case "client:settings" -> minecraft.gui.setScreen(parent instanceof kiru.swing.ui.CompanionSettingsScreen ?
                parent : new kiru.swing.ui.CompanionSettingsScreen(this));
            case "search" -> browse(filter,value);
            case "reset-all" -> resetAll();
            case "cancel" -> escapePending();
            case "apply" -> { if (proposal!=null) assign(active,proposal); }
            case "keyboard" -> { showPad = !showPad; refresh(""); }
            default -> {
                int sep = id.indexOf(':');
                if (sep<0) return;
                String action = id.substring(0,sep), target = id.substring(sep+1);
                if (action.equals("filter")) {
                    for (var tab : Filter.values()) if (tab.name().equals(target)) browse(tab,query);
                    return;
                }
                if (action.equals("propose")) {
                    if (active!=null && index.key(target)!=null) {
                        confirmingReset = false;
                        var candidate=index.key(target);
                        proposal = candidate.equals(proposal) || target.equals(active.mapping().saveString()) ? null : candidate;
                        refresh("");
                    }
                    return;
                }
                var e=index.find(target);
                if (e==null || !shown.contains(e)) return;
                switch (action) {
                    case "select" -> select(e,false);
                    case "bind" -> select(e,true);
                    case "reset" -> assign(e,e.mapping().getDefaultKey());
                    case "clear" -> assign(e,InputConstants.UNKNOWN);
                }
            }
        }
    }

    private void initNative() {
        tools.clear();
        viewport.clear();
        w=Math.min(672,width-12);
        h=Math.min(402,height-12);
        x=(width-w)/2;
        y=(height-h)/2;
        split=Math.clamp((int)(w*.49),120,330);
        top=y+65;
        listHeight=Math.max(28,h-95);
        search=addRenderableWidget(new EditBox(font,x+10,y+9,w-83,20,Component.literal("Rechercher un raccourci")));
        search.setHint(Component.literal("Action ou touche…"));
        search.setTextShadow(false);
        search.setMaxLength(Math.max(80,query.length()));
        search.setValue(query);
        search.setResponder(value -> browse(filter,value));
        addRenderableWidget(new FlatButton(x+w-66,y+9,56,"Retour",this::onClose));
        buildNativeRows();
    }

    private FlatButton button(String label,int left,int upper,int width,Runnable action) {
        var b=addRenderableWidget(new FlatButton(left,upper,width,label,action));
        tools.add(b);
        return b;
    }

    private void buildNativeRows() {
        for (var widget : tools) removeWidget(widget);
        tools.clear();
        viewport.clear();
        int slot=Math.min(86,(w-20)/3);
        for (var tab : Filter.values()) {
            var b=button(tab.label,x+10+slot*tab.ordinal(),y+36,slot-3,()->browse(tab,query));
            b.active=tab!=filter;
        }
        for (int i=0;i<shown.size();i++) {
            var e=shown.get(i);
            var b=button(e.action().label(),x+28,top+i*ROW+4,split-40,()->select(e,false));
            b.setTooltip(Tooltip.create(Component.literal(e.binding()+(e.shared()?" · "+e.clashes():""))));
            viewport.add(b);
        }
        int left=x+split+10,span=w-split-20,bottom=y+h-10;
        if (active!=null && proposal!=null) {
            button("Annuler",left,bottom-21,span/2-2,this::escapePending);
            button("Appliquer",left+span/2+2,bottom-21,span/2-2,()->assign(active,proposal));
        } else if (active!=null && !confirmingReset) {
            button(capture!=null?"Appuyez…":"Modifier",left,bottom-45,span,()->select(active,true));
            button("Rétablir",left,bottom-21,span/2-2,()->assign(active,active.mapping().getDefaultKey())).active=!active.mapping().isDefault();
            button("Effacer",left+span/2+2,bottom-21,span/2-2,()->assign(active,InputConstants.UNKNOWN)).active=!active.unbound();
        }
        button(confirmingReset?"Confirmer":"Tout rétablir",x+10,bottom-16,split-20,this::resetAll).active=index.changed()>0;
        if (confirmingReset) button("Annuler",left,bottom-16,span,this::escapePending);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        if (search==null) initNative();
        UiTheme.screen(g,x,y,w,h);
        int offset=scroll.prepare(page,shown.size(),1,ROW,listHeight);
        if (restore!=null) {
            page=scroll.restore(restore);
            restore=null;
            offset=(int)Math.round(scroll.motion.position());
        }
        viewport.move(offset,x+7,top,split-9,listHeight);
        g.enableScissor(x+7,top,x+split-2,top+listHeight);
        for(int i=Math.max(0,offset/ROW);i<Math.min(shown.size(),(offset+listHeight)/ROW+1);i++) {
            var e=shown.get(i);
            int ry=top+i*ROW-offset;
            if (e==active) UiTheme.rounded(g,x+8,ry,split-14,ROW-2,ClientSkin.RAISED);
            ModuleIdentity.draw(g,e.action().icon(),x+11,ry+8,13);
            if (e.shared()) g.fill(x+split-10,ry+10,x+split-8,ry+18,UiTheme.GOLD);
        }
        g.disableScissor();
        scroll.bar(g,x+split-5,top,listHeight);
        int left=x+split+10,span=w-split-20,bottom=y+h-10;
        if (confirmingReset || active==null) {
            UiTheme.label(g,confirmingReset?message:"Aucun résultat",left,top+12,span,.9f,UiTheme.TEXT,true);
        } else {
            UiTheme.label(g,active.action().label(),left,top+4,span,1,UiTheme.TEXT,true);
            UiTheme.rounded(g,left,top+22,span,29,ClientSkin.RAISED);
            String name=proposal==null ? active.binding() : ShortcutIndex.label(proposal)+" ?";
            UiTheme.label(g,capture!=null?"Clavier ou souris":name,left+6,top+31,span-12,1.05f,UiTheme.ACCENT,true);
            if (top+66<bottom-45) {
                String clashes=proposal==null ? active.clashes() : index.conflicts(active.mapping(),proposal.getName());
                String hint=capture!=null?"Échap pour annuler":!clashes.isEmpty()?"Aussi utilisé par "+clashes:"Par défaut · "+active.defaultKey();
                UiTheme.label(g,hint,left,top+56,span,.78f,!clashes.isEmpty()?UiTheme.GOLD:UiTheme.MUTED,false);
            }
            if (top+86<bottom-45) UiTheme.label(g,active.action().hint(),left,top+75,span,.78f,UiTheme.MUTED,false);
        }
        viewport.render(this,g,mx,my,dt);
    }
}
