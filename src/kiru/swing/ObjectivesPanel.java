package kiru.swing;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.DisplaySlot;
import kiru.swing.hud.UiTheme;

public final class ObjectivesPanel {
    private static ItemLore lastLore;
    private static List<Component> visible = List.of();

    public static void draw(GuiGraphicsExtractor graphics, boolean preview) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || !preview && minecraft.gui.hud.isHidden()
                || !preview && (!MineriteCompanion.objectivesEnabled() || !kiru.swing.hud.HudLayout.gameplay(minecraft.gui.screen())
                || !kiru.swing.hud.HudLayout.panel(kiru.swing.hud.HudLayout.Widget.OBJECTIVES).visible)) { return; }
        ItemLore lore = minecraft.player.getMainHandItem().get(DataComponents.LORE);
        if (lore != lastLore) {
            lastLore = lore;
            visible = lore == null ? List.of() : ObjectiveLines.select(lore.lines().stream().map(Component::getString).toList())
                    .stream().map(index -> lore.lines().get(index)).toList();
        }
        List<Component> lines = visible;
        if (lines.isEmpty() && preview) {
            lines = List.of(kiru.swing.i18n.FrenchUI.component("Evolution objectives").withColor(0xFFCC66),
                    kiru.swing.i18n.FrenchUI.component("✓ Mine fragments").withColor(0x70D6C5),
                    kiru.swing.i18n.FrenchUI.component("✗ Reach level 66/100"), kiru.swing.i18n.FrenchUI.component("✗ Mine debris 109/250"));
        }
        if (lines.isEmpty()) { return; }
        var font = minecraft.font;
        int goals = lines.size() - 1;
        int completed = (int) lines.stream().skip(1).filter(line -> kiru.swing.hud.GoalProgress.complete(line.getString())).count();
        int rawWidth = Math.clamp(lines.stream().mapToInt(font::width).max().orElse(0) + 24, 226, 300);
        if(kiru.swing.web.WebHud.collecting())rawWidth=280;
        int rawHeight = (kiru.swing.web.WebHud.collecting()?87+goals*24:63+goals*19);
        var dimensions = kiru.swing.hud.HudLayout.panel(kiru.swing.hud.HudLayout.Widget.OBJECTIVES).bounds(graphics.guiWidth(), graphics.guiHeight(), rawWidth, rawHeight, 0, 0);
        int width = dimensions.width();
        int height = dimensions.height();
        int x = graphics.guiWidth() - width - 8;
        int y = Math.max(36, (graphics.guiHeight() - height) / 2);
        var scoreboard = minecraft.level.getScoreboard();
        var objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        var team = minecraft.player.getTeam();
        if (team != null && team.getColor().isPresent()) {
            var teamObjective = scoreboard.getDisplayObjective(team.getColor().get().displaySlot());
            if (teamObjective != null) { objective = teamObjective; }
        }
        if (objective != null) {
            var entries = scoreboard.listPlayerScores(objective).stream().filter(entry -> !entry.isHidden()).limit(15).toList();
            int serverTop = graphics.guiHeight() / 2 - entries.size() * 6 - 10;
            int serverBottom = graphics.guiHeight() / 2 + entries.size() * 3;
            if (serverTop - height - 8 >= 36) { y = serverTop - height - 8; }
            else if (serverBottom + 8 + height < graphics.guiHeight() - 40) { y = serverBottom + 8; }
            else {
                int serverWidth = Math.max(font.width(objective.getDisplayName()), entries.stream()
                        .mapToInt(entry -> font.width(entry.ownerName()) + 70).max().orElse(0));
                x = Math.max(8, x - serverWidth - 12);
                y = 36;
            }
        }
        var box = kiru.swing.hud.HudLayout.place(kiru.swing.hud.HudLayout.Widget.OBJECTIVES, graphics, rawWidth, rawHeight, x, y);
        if(kiru.swing.web.WebHud.collecting()){
            var html=new StringBuilder(kiru.swing.web.WebHud.header("Évolution de la pioche",completed+" / "+goals));
            html.append("<div class='note'>").append(kiru.swing.web.WebHud.rich(lines.getFirst())).append("</div>");
            for(var line:lines.subList(1,lines.size())){double fraction=kiru.swing.hud.GoalProgress.fraction(line.getString());html.append("<div class='goal ").append(kiru.swing.hud.GoalProgress.complete(line.getString())?"done":"").append("'><div class='goal-label'>").append(kiru.swing.web.WebHud.rich(line)).append("</div>");if(fraction>=0)html.append("<div class='track'><b style='width:").append(Math.clamp(fraction*100,0,100)).append("%'></b></div>");html.append("</div>");}
            html.append("<div class='foot'><span>Objectifs terminés</span><span>").append(completed).append(" / ").append(goals).append("</span></div>");
            kiru.swing.web.WebHud.panel(kiru.swing.hud.HudLayout.Widget.OBJECTIVES,box,rawWidth,rawHeight,html.toString());return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate((float) box.x(), (float) box.y());
            graphics.pose().scale(box.scale(), box.scale());
            kiru.swing.hud.HudLayout.background(graphics,kiru.swing.hud.HudLayout.Widget.OBJECTIVES,rawWidth,rawHeight);
            var header = lines.getFirst();
            float headerScale = Math.min(1, (rawWidth - 24f) / Math.max(1, font.width(header)));
            graphics.pose().pushMatrix(); graphics.pose().translate(12, 12); graphics.pose().scale(headerScale, headerScale);
            kiru.swing.i18n.FrenchUI.draw(graphics,font, header, 0, 0, UiTheme.TEXT, false); graphics.pose().popMatrix();
            UiTheme.title(graphics, font, "Pickaxe objectives", 12, 26, .8f, UiTheme.MUTED);
            for (int index = 1; index < lines.size(); index++) {
                int rowY = 43 + (index - 1) * 19;
                var line = lines.get(index);
                double fraction = kiru.swing.hud.GoalProgress.fraction(line.getString());
                boolean bar=fraction>=0 && kiru.swing.hud.HudLayout.decorations(kiru.swing.hud.HudLayout.Widget.OBJECTIVES);
                float scale = Math.min(1, (rawWidth - (bar?64f:24f)) / Math.max(1, font.width(line)));
                graphics.pose().pushMatrix(); graphics.pose().translate(12, rowY); graphics.pose().scale(scale, scale);
                kiru.swing.i18n.FrenchUI.draw(graphics,font, line, 0, 0, UiTheme.TEXT, false); graphics.pose().popMatrix();
                if (bar) {
                    graphics.fill(rawWidth-48, rowY + 3, rawWidth - 12, rowY + 6, UiTheme.LINE);
                    if (fraction > 0) { graphics.fill(rawWidth-48, rowY + 3, rawWidth-48 + (int) Math.max(1, 36 * fraction), rowY + 6, fraction >= 1 ? UiTheme.ACCENT : UiTheme.MUTED); }
                }
            }
            int footer = rawHeight - 19;
            UiTheme.rule(graphics, 12, footer - 6, rawWidth - 24);
            UiTheme.title(graphics, font, "Objectives complete", 12, footer, .8f, UiTheme.MUTED);
            String summary = completed + " / " + goals;
            UiTheme.title(graphics, font, summary, rawWidth - 12 - (int) (font.width(summary) * .8), footer, .8f, UiTheme.MUTED);
        } finally {
            kiru.swing.hud.HudLayout.end(graphics);
            graphics.pose().popMatrix();
        }
    }
}
