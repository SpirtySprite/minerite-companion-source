package kiru.swing.hud;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import kiru.swing.stats.MiningStats;
import kiru.swing.stats.SessionBook;
import kiru.swing.stats.StatsScreen;
import kiru.swing.web.WebHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class SessionHud {
    private static final List<SessionBook.Drop> SAMPLES = List.of(sample("Diamond", "minecraft:diamond", 1248), sample("Emerald", "minecraft:emerald", 642),
            sample("Ancient debris", "minecraft:ancient_debris", 109), sample("Amethyst shard", "minecraft:amethyst_shard", 36));

    private static final SessionDropPager pager = new SessionDropPager();
    private static SessionBook.Session noticeSession;
    private static SessionBook.Drop recentDrop;
    private static long recentAmount, noticeUntil;
    public static void gained(SessionBook.Session session,SessionBook.Drop drop,long amount){
        long now=System.nanoTime();
        recentAmount=(recentDrop==drop && noticeSession==session && now<noticeUntil)?recentAmount+amount:amount;
        recentDrop=drop;
        noticeSession=session;
        noticeUntil=now+1_800_000_000L;
    }
    static void drawGain(GuiGraphicsExtractor g){
        if(recentDrop==null || noticeSession!=MiningStats.book.active || System.nanoTime()>=noticeUntil)return;
        var font=Minecraft.getInstance().font;
        String label="+"+recentAmount+" "+recentDrop.name;
        int w=Math.min(g.guiWidth()-12,Math.min(190,font.width(label)+33));
        int x=(g.guiWidth()-w)/2,y=g.guiHeight()-78;
        var status=HudLayout.bounds.get(HudLayout.Widget.STATUS);
        if(status!=null && x<status.x()+status.width() && x+w>status.x()
                && y<status.y()+status.height() && y+22>status.y())y=Math.max(2,status.y()-26);
        UiTheme.roundedRaw(g,x,y,w,22,0xde171d26);
        g.item(MiningStats.icon(recentDrop),x+4,y+3);
        UiTheme.label(g,label,x+25,y+7,w-29,.9f,UiTheme.TEXT,false);
    }

    public static void draw(GuiGraphicsExtractor g, boolean preview) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || (!preview && (mc.gui.hud.isHidden() || !HudLayout.gameplay(mc.gui.screen()) || !HudLayout.panel(HudLayout.Widget.SESSION).visible))) { return; }
        var session = MiningStats.book.active;
        var drops = session == null ? List.<SessionBook.Drop>of() : session.drops.values().stream()
                .sorted(Comparator.comparingLong((SessionBook.Drop drop) -> drop.count).reversed().thenComparing(drop -> drop.name)).toList();
        boolean sample = preview && drops.isEmpty() && (!(mc.gui.screen() instanceof HudEditor editor) || editor.examples());
        if (sample) { drops = SAMPLES; }
        boolean idle = drops.isEmpty() && (session == null || session.payoutCount == 0 || session.earnings.signum() == 0);
        int rows = Math.min(HudLayout.settings.dropRows, drops.size());
        int pages = rows == 0 ? 1 : (drops.size() + rows - 1) / rows;
        int page = preview ? 0 : pager.current(session, pages, System.nanoTime());
        boolean income = sample || (session != null && session.payoutCount > 0 && session.earnings.signum() != 0);
        int rawWidth = idle ? 140 : 212;
        int dropsTop = income ? 45 : 24;
        int rawHeight = idle ? 30 : drops.isEmpty() ? 46 : dropsTop + 16 + 17 * rows + 5;
        String title = session != null && session.paused ? "Session en pause" : "Session de minage";
        String time = StatsScreen.duration(sample ? 754000 : session == null ? 0 : session.elapsedMillis);
        String money = sample ? "18.94k $" : income ? HudNumbers.compact(session.earnings) + " $" : "";
        String rate = "";
        if (income && HudLayout.settings.showHourlyIncome && (sample || session.elapsedMillis >= 1000)) {
            rate = sample ? "90.43k" : HudNumbers.compact(session.earnings.multiply(BigDecimal.valueOf(3_600_000))
                    .divide(BigDecimal.valueOf(session.elapsedMillis), 2, RoundingMode.HALF_UP));
            rate += " $ / h";
        }
        long total = sample ? 2035 : session == null ? 0 : session.totalDrops();
        String dropCount = HudNumbers.compact(BigDecimal.valueOf(total));
        if (pages > 1) dropCount += " · " + (page + 1) + "/" + pages;
        var dimensions = HudLayout.settings.session.bounds(g.guiWidth(), g.guiHeight(), rawWidth, rawHeight, 0, 0);
        var box = HudLayout.place(HudLayout.Widget.SESSION, g, rawWidth, rawHeight, 10, Math.max(48, g.guiHeight() - dimensions.height() - 45));
        if(kiru.swing.web.WebHud.collecting()){
            if (idle) {
                String html="<div class='session-idle'>"+kiru.swing.ui.ModuleIdentity.svg("session")+"<span>"+WebHud.text(title)+"</span><span class='session-time'>"+WebHud.text(time)+"</span></div>";
                kiru.swing.web.WebHud.panel(HudLayout.Widget.SESSION,box,rawWidth,rawHeight,html);
                return;
            }
            var html = new StringBuilder(WebHud.header(title,time));
            if (income) html.append("<div class='session-earned'><strong>").append(WebHud.text(money))
                    .append("</strong><span>").append(WebHud.text(rate)).append("</span></div>");
            if (!drops.isEmpty()) html.append("<div class='session-drops'><span>Objets obtenus</span><span>")
                    .append(WebHud.text(dropCount)).append("</span></div><div class='session-loot' style='--rows:").append(rows).append("'>");
            for (int index = page * rows; index < Math.min(drops.size(), (page + 1) * rows); index++) {
                var drop = drops.get(index);
                html.append(WebHud.row(WebHud.icon(MiningStats.icon(drop)), WebHud.rich(DropTitleRenderer.title(drop)),
                        HudNumbers.compact(BigDecimal.valueOf(drop.count)), -1));
            }
            if (!drops.isEmpty()) html.append("</div>");
            WebHud.panel(HudLayout.Widget.SESSION, box, rawWidth, rawHeight, html.toString());
            return;
        }
        g.pose().pushMatrix();
        try {
            g.pose().translate((float) box.x(), (float) box.y()); g.pose().scale(box.scale(), box.scale());
            HudLayout.background(g,HudLayout.Widget.SESSION,rawWidth,rawHeight);
            if (idle) {
                int clockWidth=Math.round(mc.font.width(time)*.76f);
                UiTheme.label(g,title,9,10,rawWidth-clockWidth-23,.84f,UiTheme.TEXT,false);
                UiTheme.title(g,mc.font,time,rawWidth-9-clockWidth,11,.76f,UiTheme.MUTED);
                return;
            }
            UiTheme.title(g, mc.font, title, 9, 8, .86f, UiTheme.TEXT);
            int clockX = rawWidth - 9 - Math.round(mc.font.width(time) * .75f);
            UiTheme.title(g, mc.font, time, clockX, 9, .75f, UiTheme.MUTED);
            if (session != null && session.paused) UiTheme.rounded(g, clockX - 7, 11, 3, 3, UiTheme.GOLD);
            if (income) {
                UiTheme.title(g, mc.font, money, 9, 24, 1.4f, UiTheme.ACCENT);
                UiTheme.title(g, mc.font, rate, rawWidth - 9 - Math.round(mc.font.width(rate) * .8f), 28, .8f, UiTheme.MUTED);
            }
            if (drops.isEmpty()) return;
            UiTheme.rule(g, 9, dropsTop, rawWidth - 18);
            UiTheme.title(g, mc.font, "Objets obtenus", 9, dropsTop + 5, .76f, UiTheme.MUTED);
            UiTheme.title(g, mc.font, dropCount, rawWidth - 9 - Math.round(mc.font.width(dropCount) * .76f), dropsTop + 5, .76f, UiTheme.MUTED);
            for (int index = page * rows; index < Math.min(drops.size(), (page + 1) * rows); index++) {
                var drop = drops.get(index);
                int y = dropsTop + 16 + (index - page * rows) * 17;
                g.item(MiningStats.icon(drop), 8, y);
                String amount = HudNumbers.compact(BigDecimal.valueOf(drop.count));
                int textWidth = rawWidth - mc.font.width(amount) - 43;
                DropTitleRenderer.draw(g, mc.font, drop, 28, y + 4, textWidth);
                UiTheme.title(g, mc.font, amount, rawWidth - 9 - mc.font.width(amount), y + 4, 1f, UiTheme.TEXT);
            }
        } finally { kiru.swing.hud.HudLayout.end(g); g.pose().popMatrix(); }
    }

    private static SessionBook.Drop sample(String name, String item, long count) {
        var drop = new SessionBook.Drop(item, "", name); drop.count = count; return drop;
    }
}
