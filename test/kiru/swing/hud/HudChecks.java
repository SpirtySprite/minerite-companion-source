package kiru.swing.hud;

import com.google.gson.Gson;

public final class HudChecks {
    private static void checkSessionPaging() {
        var pager = new SessionDropPager();
        var session = new kiru.swing.stats.SessionBook.Session();
        long start = 10_400_000_000L;
        require(pager.current(session, 1, start - 1) == 0, "Single drop page");
        require(pager.current(session, 2, start) == 0, "New drops skipped the first page");
        require(pager.current(session, 3, start + 5_999_999_999L) == 0, "Adding drops shortened the reading time");
        require(pager.current(session, 3, start + 6_000_000_000L) == 1, "Second drop page never appeared");
        require(pager.current(session, 3, start + 12_000_000_000L) == 2, "Third drop page never appeared");
        require(pager.current(session, 2, start + 13_000_000_000L) == 1, "Removed drop page remained selected");
        require(pager.current(session, 2, start + 19_000_000_000L) == 0, "Drop pages failed to wrap");
        require(pager.current(session, 2, start + 25_000_000_000L) == 1, "Second cycle failed");
        require(pager.current(new kiru.swing.stats.SessionBook.Session(), 2, start + 26_000_000_000L) == 0, "New session inherited old page");
    }

    public static void main(String[] args) {
        checkEditHistory();
        checkSessionPaging();
        var session = new PanelLayout.Bounds(5, 68, 162, 122, .76f);
        var meters = new PanelLayout.Bounds(60, 154, 222, 73, 1);
        var pinned = new HudPacking.Request(session, true, false);
        var meterRequest = new HudPacking.Request(meters, false, true);
        var fitted = HudPacking.arrange(java.util.List.of(pinned, meterRequest), 342, 256, .4f);
        require(fitted.getFirst().equals(session), "Status packing moved the session");
        var fittedStatus = fitted.getLast();
        require(fittedStatus.y()+fittedStatus.height()==227 && fittedStatus.scale()>=.4f
                && !HudPacking.overlaps(session,fittedStatus,0), "Compact session obscured by status meters");
        require(HudPacking.arrange(java.util.List.of(meterRequest),342,256,.4f).getFirst().equals(meters),
                "Status failed to return to its preferred size and position");
        var manual = new PanelLayout.Bounds(4, 4, 40, 85, 1);
        var statusAnchor = new PanelLayout.Bounds(70, 95, 90, 22, 1);
        var automatic = new HudPacking.Request(new PanelLayout.Bounds(6, 8, 92, 63, 1), false, false);
        var requests = java.util.List.of(new HudPacking.Request(manual, true, false), new HudPacking.Request(statusAnchor, false, true), automatic, automatic, automatic);
        var crowded = HudPacking.arrange(requests, 230, 122,.4f);
        require(crowded.get(0).equals(manual) && crowded.get(1).equals(statusAnchor), "Auto-fit altered a pinned panel or status anchor");
        require(crowded.get(2).scale() < 1 && crowded.get(2).scale() == crowded.get(4).scale(), "Crowded widgets were not scaled together");
        for (int i=0; i<crowded.size(); i++) for (int j=i+1; j<crowded.size(); j++)
            require(!HudPacking.overlaps(crowded.get(i), crowded.get(j), 0), "Compact HUD panels cover each other");
        var compact=new HudPacking.Request(new PanelLayout.Bounds(6,8,50,33,.43f),false,false);
        var mixed=java.util.List.of(requests.get(0),requests.get(1),automatic,automatic,automatic,compact);
        require(HudPacking.arrange(mixed,230,122,.4f).getLast().scale()>=.3999f,"Packing shrank a panel below its editable size");
        var chatDefaults=new Gson().fromJson("{}",kiru.swing.modules.ModuleSettings.ChatStyle.class);
        require(chatDefaults.messageCards&&chatDefaults.compactClosed&&chatDefaults.hoverHighlight,"Old chat config did not receive redesigned defaults");
        chatDefaults.opacity=0;chatDefaults.sanitize();
        require(chatDefaults.opacity==0&&new Gson().fromJson(new Gson().toJson(chatDefaults),kiru.swing.modules.ModuleSettings.ChatStyle.class).opacity==0,"Chat cannot retain a transparent background");
        for(int frame:new int[]{120,180,220,320,600})for(int heading:new int[]{24,80,120})for(int status:new int[]{50,110,190}){
            var badge=ChatVisualRules.header(frame,heading,status);
            if(badge.visible())require(badge.x()>=20+heading+12&&badge.x()+badge.width()<=frame-4,"Translated chat badge overlaps heading or frame");
        }
        require(!ChatVisualRules.header(140,24,110).visible(),"Narrow chat displays a clipped status badge");
        var widePanel=new PanelLayout.Bounds(54,63,149,28,1);
        for(var corner:HudEditorGeometry.Corner.values()){
            require(HudEditorGeometry.Corner.at(widePanel,corner.x(widePanel),corner.y(widePanel))==corner,"Visible corner cannot be grabbed");
            double sx=corner.left?-1:1,sy=corner.top?-1:1;
            var a=corner.resize(widePanel,15*sx,14.99*sy,1,2.5,320,240);
            var b=corner.resize(widePanel,15*sx,15.01*sy,1,2.5,320,240);
            require(Math.abs(a.scale()-b.scale())<.002,"Resize jumps when crossing the diagonal");
            for(int distance:new int[]{-1000,-24,0,20,1000}){
                var resized=corner.resize(widePanel,distance*sx,distance*sy,1,2.5,320,240);
                require(resized.x()>=0&&resized.y()>=0&&resized.x()+resized.width()<=320&&resized.y()+resized.height()<=240,"Handle moved panel outside viewport");
                require((corner.left?resized.x()+resized.width():resized.x())==(corner.left?203:54)
                    &&(corner.top?resized.y()+resized.height():resized.y())==(corner.top?91:63),"Opposite edge moved during resize");
            }
        }
        for(int sw:new int[]{320,426,640,960,1920})for(int sh:new int[]{240,360,540,1080})for(boolean top:new boolean[]{false,true})for(int trayHeight:new int[]{31,119,140,154}){
            var inspector=HudEditorGeometry.fit(sw,sh,top,trayHeight);
            require(inspector.x()>=0&&inspector.y()>=0&&inspector.x()+inspector.width()<=sw&&inspector.y()+inspector.height()<=sh,"HUD inspector escaped screen");
            require(inspector.width()>=304&&inspector.width()<=430,"HUD editor reintroduced a full-width bar");
            if(!top)require(!inspector.contains(sw/2,12),"HUD editor still intercepts top-edge ore alerts");
        }
        var leftPanel=new PanelLayout.Bounds(8,94,160,50,1);
        var rightPanel=new PanelLayout.Bounds(312,94,160,50,1);
        var rightTools=HudEditorGeometry.beside(480,300,true,119,leftPanel);
        var leftTools=HudEditorGeometry.beside(480,300,false,119,rightPanel);
        require(rightTools.x()>leftPanel.x()+leftPanel.width()&&rightTools.y()==8,"Native upper inspector covers the panel");
        require(leftTools.x()+leftTools.width()<rightPanel.x()&&leftTools.y()+leftTools.height()==292,"Native lower inspector covers the panel");
        Object firstMessage=new Object(),secondMessage=new Object();
        var cards=ChatFeedRules.cards(java.util.List.of(new ChatFeedRules.Line(firstMessage,80,1),new ChatFeedRules.Line(firstMessage,140,1),new ChatFeedRules.Line(secondMessage,30,.5f)),200,true);
        require(cards.size()==2&&cards.getFirst().first()==0&&cards.getFirst().last()==1&&cards.getFirst().width()==164,"Wrapped message split into separate cards");
        require(cards.getFirst().height(12)==22&&cards.getFirst().top(200,12)==177&&cards.get(1).top(200,12)==165,"Message card no longer follows native line positions");
        require(ChatFeedRules.cards(java.util.List.of(new ChatFeedRules.Line(firstMessage,10,0)),200,true).isEmpty(),"Expired message left a background behind");
        require(ChatFeedRules.cards(java.util.List.of(new ChatFeedRules.Line(firstMessage,1000,1)),64,true).getFirst().width()==64,"Message card escaped narrow chat width");
        for(int sh:new int[]{240,360,720})for(double scale:new double[]{.5,.85,1})for(int line:new int[]{9,12,16}){
            int count=ChatVisualRules.lineLimit(sh,scale,line,1000);
            require(count*line+44<=(sh-40)/scale,"Chat header escaped top of viewport");
        }
        require(UtilityRules.position(-.1,false).equals("-1"),"Negative coordinate must use block floor");
        require(UtilityRules.position(1.25,true).equals("1.3"),"Decimal coordinate formatting changed");
        var slots=new java.util.HashSet<Integer>();
        for(int row=0;row<4;row++)for(int col=0;col<9;col++)require(slots.add(UtilityRules.inventorySlot(row,col)),"Preview duplicates an inventory slot");
        require(slots.size()==36 && slots.contains(0) && slots.contains(35) && UtilityRules.inventorySlot(0,0)==9 && UtilityRules.inventorySlot(3,0)==0,"Preview must show inventory above hotbar in vanilla order");
        var migrated=new Gson().fromJson("{\"dropRows\":6}",HudLayout.Settings.class);
        require(migrated.fps!=null && migrated.coordinates!=null && migrated.inventory!=null && migrated.coordinateAngles && migrated.dropRows==6,"Old HUD config migration loses new modules or existing settings");
        var glyphs = new java.util.LinkedHashMap<String, String>();
        try {
            var json = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("assets/kiru/rarity-glyphs.json"))).getAsJsonObject();
            json.entrySet().forEach(e -> glyphs.put(e.getKey(), e.getValue().getAsString()));
        } catch (Exception failure) { throw new IllegalStateException("Missing glyph fixture", failure); }
        for (var glyph : glyphs.entrySet()) {
            String original = "Fragment de Netherite · " + glyph.getKey();
            var name = DropDisplayName.of(original, "nexo:fragment", glyphs);
            require(name.name().equals("Fragment de Netherite") && !name.rarity().isEmpty() && name.color() != 0, "Rarity glyph not replaced: " + glyph.getValue());
            require(!name.full().contains(glyph.getKey()) && !name.name().endsWith("·"), "Label left unreadable trailing glyph/separator");
        }
        var antique = DropDisplayName.of("Fragment de Netherite >", "nexo:ancient_debris_antique", java.util.Map.of());
        require(antique.rarity().equals("Antique") && antique.name().equals("Fragment de Netherite"), "Antique suffix confused with ancient debris");
        var legendary = DropDisplayName.of("Fragment de Netherite · \ua590", "", glyphs);
        require(legendary.rarity().equals("Legendary"), "Legendary glyph not readable");
        require(DropDisplayName.of("Netherite Scrap", "minecraft:netherite_scrap", glyphs).full().equals("Netherite Scrap"), "Plain item acquired a fake rarity");
        for (int sw : new int[]{320, 426, 640, 960}) {
            for (int sh : new int[]{240, 270, 360, 540}) {
                for (int total : new int[]{1, 3, 10, 50}) {
                    var popup = SuggestionPopupLayout.fit(sw, sh, sw - 10, 800, total, 10);
                    require(popup.x() - 6 >= 0 && popup.x() + popup.width() + 6 <= sw && popup.y() - 30 >= 0, "Command popup escaped viewport");
                    require(popup.y() + popup.rows() * 20 + 24 <= sh - 34, "Command popup overlaps composer");
                    for (int row = 0; row < popup.rows(); row++) {
                        require(popup.rowAt(popup.x() + 1, popup.y() + row * 20 + 10) == row, "Command row hit target differs from render");
                    }
                    require(popup.rowAt(popup.x() + 10, popup.y() - 1) == -1 && popup.chromeContains(popup.x() + 10, popup.y() - 1), "Header click leaks into suggestions");
                }
            }
        }
        for (int sw : new int[]{320, 426, 640, 960}) {
            for (double scale : new double[]{.5, .85, 1}) {
                int composer = ChatVisualRules.composerWidth(sw, 320, scale);
                require(composer + 16 <= sw && composer >= 220, "Composer doesn't fit viewport");
            }
        }
        require(GoalProgress.fraction("1\u202f500 / 3\u202f000") == .5, "French narrow space grouping");
        require(GoalProgress.fraction("1\u00a0500 / 3\u00a0000") == .5, "French nonbreaking space grouping");
        require(GoalProgress.fraction("Mine debris 109/250") == 109.0 / 250, "Goal counter parse failed");
        require(GoalProgress.fraction("Mine fragments 1,500 / 3,000") == .5, "Grouped objective numbers failed");
        require(GoalProgress.fraction("✓ Mine fragments") == 1 && GoalProgress.complete("  ✔ Complete"), "Completed objective not retained");
        require(GoalProgress.fraction("Posséder un fragment") == -1 && GoalProgress.fraction("0/0") == -1, "Unknown progress fabricated");
        require(ChatVisualRules.fade(0) == 1 && ChatVisualRules.fade(180) > .99 && ChatVisualRules.fade(200) == 0, "Chat fade timing changed");
        require(Math.abs(ChatVisualRules.fade(190) - .25) < .0001, "Chat fade no longer matches native text");
        for (int preferred = 9; preferred <= 16; preferred++) {
            for (int step = 0; step <= 20; step++) {
                double original = step / 20.0;
                int rendered = (int) (9 * (1 + ChatVisualRules.spacing(original, preferred)));
                int hitHeight = ChatVisualRules.lineHeight((int) (9 * (1 + original)), preferred);
                require(rendered == hitHeight, "Chat drawing and clickable text spacing disagree");
            }
        }
        for (int sw : new int[]{320, 426, 640, 854, 960, 1280}) {
            for (int sh : new int[]{240, 270, 360, 480, 720}) {
                var hub = HubGeometry.fit(sw, sh);
                var index = HubGeometry.fit(sw,sh,kiru.swing.ui.UiOptions.Layout.STANDARD);
                require(index.index()&&index.sidebar()==0&&index.columns()>=2&&index.columns()*index.cardWidth()<=index.contentWidth(),"Default mod grid overflows its viewport");
                require(index.capacity()>=2&&index.cardY(0)>=index.y()+70&&index.listTop()+index.listHeight()<=index.y()+index.height()-30,"Module index loses rows or overlaps the navigation");
                for(int categories:new int[]{1,4,8,19})for(int active=0;active<categories;active++){
                    var tabs=kiru.swing.ui.SectionTabs.page(index.contentWidth(),categories,active,60);
                    require(tabs.start()<=active&&active<tabs.end()&&tabs.end()<=categories,"Active category vanished from its navigation page");
                    require(tabs.width()>=55&&2*tabs.offset()+(tabs.end()-tabs.start())*tabs.width()<=index.contentWidth(),"Native category tabs overlap an arrow or escape the window");
                }
                require(hub.x() >= 0 && hub.y() >= 0 && hub.x() + hub.width() <= sw && hub.y() + hub.height() <= sh, "Hub escaped viewport");
                for (int i = 0; i < hub.capacity(); i++) {
                    require(hub.cardX(i) >= hub.contentX() && hub.cardX(i) + hub.cardWidth() <= hub.contentX() + hub.contentWidth(), "Hub card escaped column");
                    require(HubGeometry.toggleContains(hub.cardX(i), hub.cardY(i), hub.cardWidth(), hub.cardX(i) + hub.cardWidth() - 16, hub.cardY(i) + 15), "Switch center not routed to switch");
                    require(!HubGeometry.toggleContains(hub.cardX(i), hub.cardY(i), hub.cardWidth(), hub.cardX(i) + 12, hub.cardY(i) + 15), "Module opening area routed to switch");
                    require(hub.cardY(i) + hub.cardHeight() <= hub.y() + hub.height() - 30, "Hub card overlaps footer");
                }
                require(!hub.split() || hub.contentX() + hub.contentWidth() <= hub.detailX() && hub.detailX() + hub.detailWidth() <= hub.x() + hub.width(), "Detail pane overlaps grid or viewport");
                require(hub.sidebar() == 0 || hub.height() >= 300, "Short hub overlaps sidebar navigation");
            }
        }
        for(int sw:new int[]{320,426,640,854,1280})for(int sh:new int[]{240,270,360,480,720}){
            var form=MenuGeometry.fit(sw,sh);
            require(form.x()>=0 && form.y()>=0 && form.x()+form.width()<=sw && form.y()+form.height()<=sh,"Settings frame escaped viewport");
            require(form.contentWidth()>=220 && form.contentX()+form.contentWidth()<=form.x()+form.width()-16,"Settings controls too narrow or escaped frame");
            for(int row=0;row<form.rows();row++)require(form.rowY(row)>=form.contentY() && form.rowY(row)+35<=form.y()+form.height()-46,"Settings row overlaps footer");
            require(form.rail()==0 || form.height()>=280,"Settings rail overlaps short screen navigation");
        }
        for(int rowWidth:new int[]{144,220,300,444})for(int textWidth:new int[]{0,20,90,500,4000}){
            int value=SettingGeometry.valueWidth(rowWidth,textWidth);
            require(value>=32&&value<=rowWidth/3,"Long setting values overlap the label column");
            require(rowWidth-value-28>=rowWidth/2-4,"Setting label has no readable space");
        }
        String serverCounters="\uf801\ua447 2,036,867\uf802 \ue01d 0\uf803 \ua437 0";
        var counters=ServerCounterRules.parse(serverCounters);
        require(counters==ServerCounterRules.parse(new String(serverCounters)),"Unchanged counters were decoded twice");
        require("22".equals(ServerCounterRules.parse("\ua447 22").get(ServerCounterRules.Counter.MONEY))
            && "23".equals(ServerCounterRules.parse("\ua447 23").get(ServerCounterRules.Counter.MONEY)),"Counter update delayed");
        String balance=ServerCounterRules.parse("\ua447 13,891,124,135").get(ServerCounterRules.Counter.MONEY);
        require(balance.equals("13,891,124,135") && ServerCounterRules.displayBalance(balance).equals("13.89b"),"Compact balance or exact wallet lost");
        require(ServerCounterRules.displayBalance("13\u202f895\u202f000\u202f000").equals("13.9b"),"Grouped balance rounding failed");
        require(ServerCounterRules.displayBalance("999999").equals("1m"),"Rounded balance suffix failed");
        for(String raw:java.util.List.of("·","999","1 234,50","2.75m"))
            require(ServerCounterRules.displayBalance(raw).equals(raw),"Unexpected balance conversion: "+raw);
        String liveBoss="\ub001\uf800\ub009\uf800\ub005\uf800\ub002\uf813\uf801\ua419 2,058,050\uf83a \ub001\uf800\ub007\uf800\ub006\uf800\ub004\uf800\ub003\uf800\ub002\uf810\uf800\ua43b 0\uf837 \ub001\uf800\ub007\uf800\ub006\uf800\ub004\uf800\ub003\uf800\ub002\uf810\uf801\ua5ba 0\uf83a";
        var liveValues=ServerCounterRules.parse(liveBoss);
        require(liveValues.size()==3&&liveValues.get(ServerCounterRules.Counter.MONEY).equals("2,058,050")&&liveValues.get(ServerCounterRules.Counter.PRESTIGE).equals("0"),"Actual live Nameplates backgrounds prevent replacement");
        require(counters.size()==3&&counters.get(ServerCounterRules.Counter.MONEY).equals("2,036,867")&&counters.get(ServerCounterRules.Counter.GEMS).equals("0"),"Live currency glyphs/zero values lost");
        require(ServerCounterRules.parse("§6\ua419 1 234,50$ | \ua43b 12k | \ua5ba 3").size()==3,"Aliases, grouping, suffixes or formatting lost");
        for(String boss:java.util.List.of("Wither","Dragon de l’End","\ua447 Chargement…","\ua447 100 blocks remaining","\ua447 2 \ua447 3"))require(ServerCounterRules.parse(boss).isEmpty(),"Unrecognised boss bar suppressed: "+boss);
        require(ServerCounterRules.parse("\ua447 1").get(ServerCounterRules.Counter.MONEY).equals("1"),"Initial server value missing");
        require(ServerCounterRules.parse("\ua447 99").get(ServerCounterRules.Counter.MONEY).equals("99"),"Live value not refreshed");
        for(int sw:new int[]{320,427,640,854,1920}){
            var counterPanel=new PanelLayout();
            var boxes=new java.util.ArrayList<PanelLayout.Bounds>();
            for(int i=0;i<3;i++){
                int[] pos=ServerCounterRules.position(sw,148,38,i);
                var box=counterPanel.bounds(sw,480,148,38,pos[0],8+pos[1]);
                for(var previous:boxes)require(box.x()+box.width()<=previous.x()||previous.x()+previous.width()<=box.x()||box.y()+box.height()<=previous.y()||previous.y()+previous.height()<=box.y(),"Default server counters overlap");
                boxes.add(box);
            }
        }
        require(HudNumbers.compact(new java.math.BigDecimal("2750000")).equals("2.75m"), "Money suffix formatting wrong");
        for(int size:new int[]{20,22,26})for(int gap:new int[]{0,3,8})for(boolean off:new boolean[]{false,true})for(boolean left:new boolean[]{false,true})for(boolean attack:new boolean[]{false,true}){
            var bar=PlayUiGeometry.hotbar(size,gap,off,left,attack);
            for(int i=0;i<9;i++){
                require(bar.slotX(i)>=0&&bar.slotX(i)+size<=bar.width(),"Hotbar slot outside frame");
                if(i>0)require(bar.slotX(i)>=bar.slotX(i-1)+size,"Hotbar slots overlap");
                if(off)require(bar.slotX(i)+size<=bar.offhand()||bar.offhand()+size<=bar.slotX(i),"Offhand overlaps main slots");
            }
            if(off)require(bar.offhand()>=0&&bar.offhand()+size<=bar.width(),"Offhand outside frame");
            if(attack)require(bar.attack()>=0&&bar.attack()+4<=bar.width(),"Attack indicator outside frame");
        }
        for(int sw:new int[]{320,427,640,854,1920})for(int sh:new int[]{240,360,540,1080})for(int count:new int[]{0,1,17,80,250,1000}){
            var tab=PlayUiGeometry.tab(sw,sh,count,87,54);
            require(tab.x()>=0&&tab.y()>=0&&tab.x()+tab.width()<=sw&&tab.y()+tab.height()<=sh,"Tab outside viewport");
            for(int i=0;i<tab.capacity();i++)require(tab.rowX(i)+tab.rowWidth()<=tab.x()+tab.width()-12&&tab.rowY(i)+23<=tab.y()+tab.height()-tab.footer(),"Tab rows overlap header/footer");
        }
        double cursor=0;
        for(int i=0;i<120;i++){double next=PlayUiGeometry.animate(cursor,8,1/60.0,true);require(next>=cursor&&next<=8,"Hotbar selection overshot");cursor=next;}
        require(Math.abs(cursor-8)<.001&&PlayUiGeometry.animate(cursor,0,.1,false)==0,"Hotbar animation convergence/toggle");
        var ui=new PlayUiSettings();ui.hotbarGap=500;ui.hotbarSize=0;ui.tabOpacity=Double.NaN;ui.sanitize();
        require(ui.hotbarGap==8&&ui.hotbarSize==20&&ui.tabOpacity==.94,"Play UI settings not sanitised");
        var uiCopy=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(ui),PlayUiSettings.class);
        require(uiCopy.hotbarGap==8&&uiCopy.tab&&uiCopy.hotbar,"Play UI defaults not persisted");
        require(HudNumbers.compact(new java.math.BigDecimal("18940")).equals("18.94k"), "Thousands formatting wrong");
        require(HudNumbers.compact(new java.math.BigDecimal("999999")).equals("1m"), "Rounded suffix boundary wrong");
        require(HudNumbers.compact(new java.math.BigDecimal("0")).equals("0"), "Zero formatting wrong");
        for (int width : new int[]{20, 180, 240, 800, 2000}) {
            float scale = TitleFit.scale(width, 160);
            require(scale > 0 && scale <= 1 && width * scale <= 160.001, "Complete item title no longer fits available space");
        }
        require(TitleFit.scale(80, 160) == 1, "Short title enlarged");
        var panel = new PanelLayout();
        var defaults = panel.bounds(640, 360, 228, 210, 8, 48);
        require(defaults.x() == 8 && defaults.y() == 48 && defaults.scale() == 1, "Automatic layout changed");
        panel.move(412, 150, 640, 360, 228, 210);
        var rightBottom = panel.bounds(640, 360, 228, 210, 8, 48);
        require(rightBottom.x() == 412 && rightBottom.y() == 150, "Drag position not retained");
        var resizedWindow = panel.bounds(1280, 720, 228, 210, 8, 48);
        require(resizedWindow.x() == 1052 && resizedWindow.y() == 510, "Screen anchors lost after resizing window");
        panel.move(-500, 9000, 640, 360, 228, 210);
        var clamped = panel.bounds(640, 360, 228, 210, 8, 48);
        require(clamped.x() == 0 && clamped.y() == 150, "Dragging allowed panel off screen");
        panel.scale = 2.5;
        var fit = panel.bounds(320, 240, 228, 354, 8, 48);
        require(fit.x() >= 0 && fit.y() >= 0 && fit.x() + fit.width() <= 320 && fit.y() + fit.height() <= 240, "Large panel did not fit small screen");
        panel.x = Double.NaN; panel.y = Double.POSITIVE_INFINITY; panel.scale = Double.NaN;
        var invalid = panel.bounds(320, 240, 228, 210, 8, 48);
        require(Float.isFinite(invalid.scale()) && invalid.x() >= 0 && invalid.y() >= 0, "Invalid config caused invalid geometry");
        panel.visible = false;
        panel.scale = .75;
        panel.move(10, 10, 320, 240, 171, 158);
        var copy = new Gson().fromJson(new Gson().toJson(panel), PanelLayout.class);
        require(!copy.visible && copy.positioned && copy.scale == .75, "Layout persistence lost preferences");
        require(defaults.contains(10, 50) && !defaults.contains(0, 0), "Editor hit testing failed");
        for (int sw : new int[]{320, 640, 1280}) {
            for (int sh : new int[]{240, 360, 720}) {
                for (double scale : new double[]{.4, .85, 1, 1.5, 2.5}) {
                    panel.scale = scale;
                    var box = panel.bounds(sw, sh, 228, 354, 8, 48);
                    require(box.width() <= sw && box.height() <= sh && box.x() + box.width() <= sw && box.y() + box.height() <= sh, "Viewport fit regression");
                }
            }
        }
        System.out.println("KIRU_HUD_CHECKS_PASSED 18 readable rarity glyphs including Antique/Legendary, 64 command popup configurations and hit targets, compact composer, native chat alignment and saved HUD layouts");
    }
    private static void checkEditHistory(){
        var panel=new PanelLayout();var original=HudEditHistory.Panel.read(panel);
        var before=new HudEditHistory.Snapshot(java.util.Map.of(HudLayout.Widget.SESSION,original),6);
        panel.x=.3;panel.y=.4;panel.positioned=true;panel.scale=1.3;panel.opacity=.65;panel.style=kiru.swing.ui.SurfaceStyle.TEXT;
        var after=new HudEditHistory.Snapshot(java.util.Map.of(HudLayout.Widget.SESSION,HudEditHistory.Panel.read(panel)),8);
        var history=new HudEditHistory();history.remember(before,after);
        require(history.canUndo()&&history.undo(after).equals(before),"HUD undo lost the original layout");
        require(history.canRedo()&&history.redo(before).equals(after),"HUD redo lost the edited layout");
        original.apply(panel);require(HudEditHistory.Panel.read(panel).equals(original),"HUD snapshot did not restore all panel preferences");
        history.undo(after);history.remember(before,after);require(!history.canRedo(),"A new edit retained an obsolete redo branch");
        var frame=after;
        for(int i=0;i<50;i++){var next=new HudEditHistory.Snapshot(frame.panels(),i+10);history.remember(frame,next);frame=next;}
        int count=0;while(history.canUndo()){frame=history.undo(frame);count++;}require(count==32,"HUD history is not bounded to 32 edits");
        System.out.println("HUD_EDIT_HISTORY_CHECKS_PASSED exact panel restoration, undo, redo, branch invalidation and bounded storage");
    }
    private static void require(boolean condition, String message) { if (!condition) { throw new IllegalStateException(message); } }
}
