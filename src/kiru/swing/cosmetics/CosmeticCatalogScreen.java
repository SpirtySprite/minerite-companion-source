package kiru.swing.cosmetics;

import java.util.ArrayList;
import java.util.List;
import kiru.swing.front.FrontTheme;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.UiOptions;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.stats.StatsScreen.FlatButton;
import kiru.swing.ui.PreviewStage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class CosmeticCatalogScreen extends Screen {
    private final Screen parent;
    private final CatalogFittingRoom fitting = new CatalogFittingRoom();
    private final List<Tile> tiles = new ArrayList<>();
    private CosmeticCatalog.Category category = CosmeticCatalog.Category.ALL;
    private CosmeticCatalog.Piece selected = CosmeticCatalog.PIECES.getFirst();
    private List<CosmeticCatalog.Piece> matches = List.of();
    private String query = "";
    private int page, x, y, innerWidth, gridWidth, detailX, detailWidth, bottom, cols, rows;
    private int searchX, searchWidth;
    private boolean trying = true, back = true, turning;
    private float rotation = -8;
    private FlatButton equip, flip, signature, previous, next;
    private EditBox search;

    public CosmeticCatalogScreen(Screen parent) {
        super(Component.literal("Catalogue des cosmétiques"));
        this.parent = parent;
    }

    @Override protected void init() {
        int pad = Math.clamp(width / 48, 7, 18);
        innerWidth = Math.min(960, width - 2 * pad);
        x = (width - innerWidth) / 2;
        bottom = height - pad;
        searchWidth = Math.clamp(innerWidth / 3, 92, 250);
        searchX = x + innerWidth - searchWidth - 57;
        search = addRenderableWidget(new EditBox(font, searchX + 6, 12, searchWidth - 12, 14,
            Component.literal("Rechercher un modèle")));
        search.setBordered(false);
        search.setTextColor(UiTheme.TEXT);
        search.setTextShadow(false);
        search.setMaxLength(80);
        search.setHint(FrontTheme.type("Rechercher un modèle…", false));
        search.setValue(query);
        search.setResponder(value -> { query = value; page = 0; refresh(true); });
        addRenderableWidget(new FlatButton(x + innerWidth - 51, 8, 51, "Retour", this::onClose));

        var categories = CosmeticCatalog.Category.values();
        int perLine = innerWidth >= 488 ? categories.length : 4;
        for (int i = 0; i < categories.length; i++) {
            var filter = categories[i];
            int column = i % perLine;
            int left = x + innerWidth * column / perLine, right = x + innerWidth * (column + 1) / perLine;
            addRenderableWidget(new Filter(left, 35 + (i / perLine) * 20, right - left - 3, filter));
        }
        y = 41 + ((categories.length + perLine - 1) / perLine) * 20;
        detailWidth = Math.clamp(innerWidth * 36 / 100, 110, 284);
        gridWidth = innerWidth - detailWidth - 8;
        detailX = x + gridWidth + 8;
        cols = Math.clamp(gridWidth / 85, 2, 5);
        rows = Math.clamp((bottom - y - 25) / 76, 1, 5);
        previous = addRenderableWidget(new FlatButton(x + gridWidth - 58, bottom - 20, 26, "‹", () -> changePage(-1)));
        next = addRenderableWidget(new FlatButton(x + gridWidth - 27, bottom - 20, 26, "›", () -> changePage(1)));
        flip = addRenderableWidget(new FlatButton(detailX + 4, bottom - 47, (detailWidth - 12) / 2, "Face / dos",
            () -> { back = !back; rotation = -8; }));
        signature = addRenderableWidget(new FlatButton(detailX + 8 + (detailWidth - 12) / 2, bottom - 47,
            (detailWidth - 12) / 2, "Signature", fitting::replay));
        equip = addRenderableWidget(new FlatButton(detailX + 4, bottom - 23, detailWidth - 8, "Équiper", this::toggle));
        tiles.clear();
        refresh(false);
    }

    private void refresh(boolean ensureVisible) {
        for (var tile : tiles) removeWidget(tile);
        tiles.clear();
        matches = CosmeticCatalog.matching(category, query);
        int capacity = cols * rows;
        page = Math.clamp(page, 0, Math.max(0, (matches.size() - 1) / capacity));
        int start = page * capacity;
        var visible = matches.subList(start, Math.min(matches.size(), start + capacity));
        if (visible.isEmpty()) inspect(null);
        else if (selected == null || !matches.contains(selected) || (ensureVisible && !visible.contains(selected))) inspect(visible.getFirst());
        for (int i = 0; i < visible.size(); i++) {
            int col = i % cols, row = i / cols;
            int left = x + gridWidth * col / cols, right = x + gridWidth * (col + 1) / cols;
            int span = bottom - y - 25;
            int top = y + span * row / rows, end = y + span * (row + 1) / rows;
            tiles.add(addRenderableWidget(new Tile(left, top, right - left - 4, end - top - 4, visible.get(i))));
        }
        previous.active = page > 0;
        next.active = start + capacity < matches.size();
        updateActions();
    }

    private void inspect(CosmeticCatalog.Piece piece) {
        selected = piece;
        trying = piece != null;
        back = piece != null && piece.category() == CosmeticCatalog.Category.WINGS;
        rotation = -8;
        fitting.select();
        updateActions();
    }

    private void updateActions() {
        if (equip == null) return;
        equip.active = selected != null;
        boolean worn = selected != null && selected.worn(LocalCosmetics.settings());
        equip.setMessage(Component.literal(worn ? "Retirer" : "Équiper"));
        boolean canReplay = selected != null && selected.category() == CosmeticCatalog.Category.WINGS && (trying || worn);
        var asset = canReplay ? LocalCosmetics.asset(selected.id()) : null;
        signature.visible = asset != null && asset.duration("flourish") > 0;
        flip.setWidth(signature.visible ? (detailWidth - 12) / 2 : detailWidth - 8);
    }

    private void toggle() {
        if (selected == null) return;
        var outfit = LocalCosmetics.settings();
        boolean wear = !selected.worn(outfit);
        selected.wear(outfit, wear);
        if (wear) outfit.enabled = true;
        trying = false;
        ModuleSettings.save();
        updateActions();
    }

    private void changePage(int direction) { page += direction; refresh(true); }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0 && mx >= x && mx < x + gridWidth && my >= y && my < bottom
            && (dy < 0 ? next.active : previous.active)) {
            changePage(dy < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            if (event.x() >= searchX && event.x() < searchX + searchWidth && event.y() >= 7 && event.y() < 28) {
                setFocused(search);
                search.mouseClicked(event, twice);
                setDragging(true);
                return true;
            }
            if (event.x() >= detailX && event.x() <= detailX + detailWidth && event.y() >= y + 32 && event.y() < bottom - 49) {
                setFocused(null);
                turning = true;
                return true;
            }
        }
        return super.mouseClicked(event, twice);
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) { return kiru.swing.ui.NativeSearch.shortcut(this,event,search)||super.keyPressed(event); }

    @Override public boolean charTyped(CharacterEvent event) {
        return search.isFocused() ? search.charTyped(event) : super.charTyped(event);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (turning) { rotation += (float) dx * 1.8f; return true; }
        return super.mouseDragged(event, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (turning) { turning = false; return true; }
        return super.mouseReleased(event);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, UiOptions.current.tint(ClientSkin.PANEL), UiOptions.current.tint(ClientSkin.CANVAS));
        FrontTheme.fit(g, getTitle().getString(), x, 12, searchX - x - 8, 1.35f, UiTheme.TEXT, true);
        UiTheme.roundedRaw(g, searchX, 7, searchWidth, 21, UiTheme.LINE);
        UiTheme.roundedRaw(g, searchX + 1, 8, searchWidth - 2, 19, UiOptions.current.tint(ClientSkin.PANEL));
        if (matches.isEmpty()) FrontTheme.fit(g, "Aucun modèle trouvé", x + 7, y + 16, gridWidth - 14, 1, UiTheme.MUTED, false);
        int pages = Math.max(1, (matches.size() + cols * rows - 1) / (cols * rows));
        String count = matches.size() + (matches.size() == 1 ? " modèle" : " modèles");
        if (pages > 1) count += "  ·  " + (page + 1) + " / " + pages;
        FrontTheme.fit(g, count, x + 2, bottom - 14, gridWidth - 64, .85f, UiTheme.MUTED, false);
        UiTheme.roundedRaw(g, detailX, y, detailWidth, bottom - y, UiOptions.current.tint(ClientSkin.PANEL));
        if (selected != null) {
            FrontTheme.fit(g, selected.label(), detailX + 8, y + 7, detailWidth - 16, 1.12f, UiTheme.TEXT, true);
            boolean worn = selected.worn(LocalCosmetics.settings());
            String state = worn ? "Équipé" : trying ? "Essayage" : "Retiré";
            FrontTheme.fit(g, selected.category().label + "  ·  " + state, detailX + 8, y + 22,
                detailWidth - 16, .80f, worn ? UiTheme.ACCENT : UiTheme.MUTED, false);
        }
        int stageTop = y + 35, stageHeight = bottom - 49 - stageTop;
        if (stageHeight > 8) {
            PreviewStage.draw(g, detailX + 4, stageTop, detailWidth - 8, stageHeight);
            if (minecraft.player != null)
                fitting.render(g, detailX + 5, stageTop + 1, detailWidth - 10, stageHeight - 2, back, rotation, trying ? selected : null);
            else if (selected != null) thumbnail(g, selected, detailX + 5, stageTop + 1, detailWidth - 10, stageHeight - 2);
        }
        super.extractRenderState(g, mx, my, delta);
    }

    private static void thumbnail(GuiGraphicsExtractor g, CosmeticCatalog.Piece piece, int x, int y, int w, int h) {
        int imageW = Math.min(w, h * 4 / 3), imageH = imageW * 3 / 4;
        var texture = Identifier.fromNamespaceAndPath("kiru", "textures/gui/wardrobe/" + piece.id() + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x + (w - imageW) / 2, y + (h - imageH) / 2,
            0, 0, imageW, imageH, 256, 192, 256, 192);
    }

    private final class Filter extends Button {
        private final CosmeticCatalog.Category filter;
        Filter(int x, int y, int w, CosmeticCatalog.Category filter) {
            super(x, y, w, 17, Component.literal(filter.label), b -> {
                category = filter; page = 0; refresh(true);
            }, DEFAULT_NARRATION);
            this.filter = filter;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            boolean current = category == filter;
            UiTheme.roundedRaw(g, getX(), getY(), getWidth(), getHeight(), current ? UiTheme.ACCENT : isHoveredOrFocused() ? UiTheme.LINE : UiOptions.current.tint(ClientSkin.PANEL));
            int tw = FrontTheme.width(filter.label, current);
            float scale = Math.min(.9f, (getWidth() - 6f) / tw);
            FrontTheme.text(g, filter.label, getX() + (int)(getWidth() - tw * scale) / 2, getY() + 4,
                scale, current ? UiTheme.contrastingInk(UiTheme.ACCENT) : UiTheme.TEXT, current);
        }
    }

    private final class Tile extends Button {
        private final CosmeticCatalog.Piece piece;
        Tile(int x, int y, int w, int h, CosmeticCatalog.Piece item) {
            super(x, y, w, h, Component.literal(item.label()), b -> inspect(item), DEFAULT_NARRATION);
            piece = item;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int edge = piece.equals(selected) ? UiTheme.ACCENT : isHoveredOrFocused() ? UiTheme.MUTED : UiTheme.LINE;
            UiTheme.roundedRaw(g,x,y,w,h,edge);
            UiTheme.roundedRaw(g,x+1,y+1,w-2,h-2,UiOptions.current.tint(ClientSkin.RAISED));
            g.fillGradient(x+3,y+3,x+w-3,y+h-19,UiOptions.current.tint(ClientSkin.RAISED),UiOptions.current.tint(ClientSkin.PANEL));
            thumbnail(g,piece,x+4,y+3,w-8,h-21);
            FrontTheme.fit(g,piece.label(),x+5,y+h-14,w-10,.9f,UiTheme.TEXT,true);
            if (piece.worn(LocalCosmetics.settings())) {
                UiTheme.roundedRaw(g,x+w-15,y+4,11,11,UiOptions.current.tint(ClientSkin.CANVAS));
                FrontTheme.text(g,"✓",x+w-13,y+4,.85f,UiTheme.ACCENT,true);
            }
        }
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
