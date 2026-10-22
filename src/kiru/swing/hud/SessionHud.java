package kiru.swing.hud;

import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import kiru.swing.stats.MiningStats;
import kiru.swing.stats.SessionBook;
import kiru.swing.stats.StatsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class SessionHud {
    private static final List<SessionBook.Drop> SAMPLES = List.of(sample("Diamond", "minecraft:diamond", 1248), sample("Emerald", "minecraft:emerald", 642),
            sample("Ancient debris", "minecraft:ancient_debris", 109), sample("Amethyst shard", "minecraft:amethyst_shard", 36));

    public static void draw(GuiGraphicsExtractor g, boolean preview) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || (!preview && (mc.gui.hud.isHidden() || mc.gui.screen() != null || !HudLayout.panel(HudLayout.Widget.SESSION).visible))) { return; }
        var session = MiningStats.book.active;
        var drops = session == null ? List.<SessionBook.Drop>of() : session.drops.values().stream()
                .sorted(Comparator.comparingLong((SessionBook.Drop drop) -> drop.count).reversed().thenComparing(drop -> drop.name)).toList();
        boolean sample = preview && drops.isEmpty();
        if (sample) { drops = SAMPLES; }
        int rows = Math.min(HudLayout.settings.dropRows, Math.max(1, drops.size()));
        int pages = Math.max(1, (drops.size() + rows - 1) / rows);
        int page = preview ? 0 : (int) ((System.nanoTime() / 6_000_000_000L) % pages);
        int rawWidth = 236;
        int rawHeight = kiru.swing.web.WebHud.collecting()?140+rows*23+(pages>1?20:0):100+rows*20+(pages>1?12:0);
        var dimensions = HudLayout.settings.session.bounds(g.guiWidth(), g.guiHeight(), rawWidth, rawHeight, 0, 0);
        var box = HudLayout.place(HudLayout.Widget.SESSION, g, rawWidth, rawHeight, 10, Math.max(48, g.guiHeight() - dimensions.height() - 45));
        if(kiru.swing.web.WebHud.collecting()){
            var html=new StringBuilder(kiru.swing.web.WebHud.header("Session de minage",StatsScreen.duration(sample?754000:session==null?0:session.elapsedMillis)));
            String money=sample?"18.94k":session==null||session.payoutCount==0?"0":HudNumbers.compact(session.earnings);
            html.append("<div class='hero'>").append(kiru.swing.web.WebHud.text(money)).append("<small>$</small></div>");
            if(HudLayout.settings.showHourlyIncome){String rate=sample?"90.43k":session==null||session.payoutCount==0||session.elapsedMillis<1000?"0":HudNumbers.compact(session.earnings.multiply(java.math.BigDecimal.valueOf(3_600_000)).divide(java.math.BigDecimal.valueOf(session.elapsedMillis),2,java.math.RoundingMode.HALF_UP));html.append("<div class='rate'><strong>").append(kiru.swing.web.WebHud.text(rate)).append("$</strong> par heure</div>");}
            html.append("<div class='divider'></div><div class='subhead'><span>OBJETS OBTENUS</span><span>").append(sample?2035:session==null?0:session.totalDrops()).append(" au total</span></div>");
            for(int index=page*rows;index<Math.min(drops.size(),(page+1)*rows);index++){var drop=drops.get(index);html.append(kiru.swing.web.WebHud.row(kiru.swing.web.WebHud.icon(MiningStats.icon(drop)),kiru.swing.web.WebHud.rich(DropTitleRenderer.title(drop)),HudNumbers.compact(java.math.BigDecimal.valueOf(drop.count)),-1));}
            if(drops.isEmpty())html.append("<p class='note'>Votre prochaine trouvaille apparaîtra ici.</p>");
            if(pages>1)html.append("<div class='foot'><span>Suite des objets</span><span>").append(page+1).append(" / ").append(pages).append("</span></div>");
            kiru.swing.web.WebHud.panel(HudLayout.Widget.SESSION,box,rawWidth,Math.max(rawHeight,112+rows*23+(pages>1?20:0)),html.toString());return;
        }
        g.pose().pushMatrix();
        try {
            g.pose().translate((float) box.x(), (float) box.y()); g.pose().scale(box.scale(), box.scale());
            HudLayout.background(g,HudLayout.Widget.SESSION,rawWidth,rawHeight);
            kiru.swing.i18n.FrenchUI.draw(g,mc.font, "Mining session", 12, 12, UiTheme.TEXT, false);
            String time = StatsScreen.duration(sample ? 12 * 60000 + 34000 : session == null ? 0 : session.elapsedMillis);
            int clockWidth = (int) (mc.font.width(time) * .8);
            UiTheme.title(g, mc.font, time, rawWidth - 12 - clockWidth, 13, .8f, UiTheme.MUTED);
            UiTheme.rounded(g, rawWidth - 21 - clockWidth, 15, 3, 3, session != null && session.paused ? UiTheme.GOLD : UiTheme.ACCENT);
            UiTheme.title(g, mc.font, "Earned this session", 12, 35, .8f, UiTheme.MUTED);
            String money = sample ? "18.94k" : session == null || session.payoutCount == 0 ? "-" : HudNumbers.compact(session.earnings);
            String amountText = money + (money.equals("-") ? "" : "$");
            float moneyScale = Math.min(1.7f, 125f / Math.max(1, mc.font.width(amountText)));
            UiTheme.title(g, mc.font, amountText, 12, 48, moneyScale, UiTheme.TEXT);
            if (HudLayout.settings.showHourlyIncome) {
                String rate = sample ? "90.43k$" : session == null || session.payoutCount == 0 || session.elapsedMillis < 1000 ? "-"
                        : HudNumbers.compact(session.earnings.multiply(java.math.BigDecimal.valueOf(3_600_000)).divide(java.math.BigDecimal.valueOf(session.elapsedMillis), 2, java.math.RoundingMode.HALF_UP)) + "$";
                UiTheme.title(g, mc.font, "Per hour", rawWidth - 12 - (int) (mc.font.width("Per hour") * .8), 35, .8f, UiTheme.MUTED);
                float rateScale = Math.min(.9f, 72f / Math.max(1, mc.font.width(rate)));
                UiTheme.title(g, mc.font, rate, rawWidth - 12 - (int) (mc.font.width(rate) * rateScale), 53, rateScale, UiTheme.TEXT);
            }
            UiTheme.rule(g, 12, 76, rawWidth - 24);
            UiTheme.title(g, mc.font, "Drops", 12, 84, .8f, UiTheme.MUTED);
            long total = sample ? 2035 : session == null ? 0 : session.totalDrops();
            String received = HudNumbers.compact(java.math.BigDecimal.valueOf(total)) + " total";
            UiTheme.title(g, mc.font, received, rawWidth - 12 - (int) (mc.font.width(received) * .8), 84, .8f, UiTheme.MUTED);
            if (drops.isEmpty()) { UiTheme.title(g, mc.font, "Your next find starts here", 12, 105, .85f, UiTheme.MUTED); }
            for (int index = page * rows; index < Math.min(drops.size(), (page + 1) * rows); index++) {
                var drop = drops.get(index); int y = 99 + (index - page * rows) * 20;
                g.item(MiningStats.icon(drop), 12, y);
                String amount = HudNumbers.compact(java.math.BigDecimal.valueOf(drop.count));
                int textWidth = rawWidth - mc.font.width(amount) - 55;
                DropTitleRenderer.draw(g, mc.font, drop, 35, y + 4, textWidth);
                kiru.swing.i18n.FrenchUI.draw(g,mc.font, amount, rawWidth - 12 - mc.font.width(amount), y + 4, UiTheme.TEXT, false);
            }
            if (pages > 1) {
                String pagination = (page + 1) + " / " + pages;
                UiTheme.title(g, mc.font, pagination, (rawWidth - (int) (mc.font.width(pagination) * .75)) / 2, rawHeight - 10, .75f, UiTheme.MUTED);
            }
        } finally { kiru.swing.hud.HudLayout.end(g); g.pose().popMatrix(); }
    }

    private static SessionBook.Drop sample(String name, String item, long count) {
        var drop = new SessionBook.Drop(item, "", name); drop.count = count; return drop;
    }
    private static String count(long amount) { return NumberFormat.getIntegerInstance(Locale.FRANCE).format(amount); }
}
