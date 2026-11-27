package de.pbil.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Hauptmenue: pro Kategorie ein farbiges Panel. Klick = an/aus, ">" = Einstellungen + Taste, Mausrad scrollt. */
public class ClickGui extends Screen {
    static final int ACCENT = 0xFFE0A526;
    private static final int ROW = 16;
    private static final int GAP = 5;
    private static final int TOP = 24;
    private static final int HEAD = 18;

    private static int scroll;

    private EditBox search;
    private static String query = "";
    private int panelW;
    private int x0;
    private int listTop;

    public ClickGui() {
        super(Component.literal("Pbil Client"));
    }

    static Button hit(int x, int y, int w, int h, Runnable action) {
        Button b = Button.builder(Component.empty(), btn -> action.run()).bounds(x, y, w, h).build();
        b.setAlpha(0f);
        return b;
    }

    static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    static int rainbow(double t) {
        return 0xFF000000 | (java.awt.Color.HSBtoRGB((float) (t - Math.floor(t)), 0.65f, 1f) & 0xFFFFFF);
    }

    private static java.util.List<Module> visible(Category c) {
        java.util.List<Module> out = new java.util.ArrayList<>();
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        for (Module m : Modules.in(c)) {
            if (q.isEmpty() || m.name.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    private int contentHeight() {
        int max = 0;
        for (Category c : Category.values()) {
            max = Math.max(max, visible(c).size());
        }
        return max * ROW;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - (this.height - listTop - 4));
    }

    @Override
    protected void init() {
        Category[] cats = Category.values();
        panelW = Math.max(70, Math.min(116, (this.width - 8) / cats.length - GAP));
        int total = cats.length * (panelW + GAP) - GAP;
        x0 = (this.width - total) / 2;
        listTop = TOP + HEAD + 2;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (search == null) {
            search = new EditBox(this.font, 0, 0, 150, 14, Component.literal("Suchen"));
            search.setMaxLength(24);
            search.setHint(Component.literal("Suchen..."));
            search.setResponder(t -> {
                query = t;
                scroll = 0;
                this.rebuildWidgets();
            });
            search.setValue(query);
        }
        search.setX((this.width - 150) / 2);
        search.setY(6);
        this.addRenderableWidget(search);
        this.setFocused(search);
        search.setFocused(true);
        for (int i = 0; i < cats.length; i++) {
            int x = x0 + i * (panelW + GAP);
            int y = listTop - scroll;
            for (Module m : visible(cats[i])) {
                final Module mod = m;
                if (y >= listTop && y + ROW <= this.height) {
                    this.addRenderableWidget(hit(x, y, panelW - 14, ROW, mod::toggle));
                    this.addRenderableWidget(hit(x + panelW - 14, y, 14, ROW,
                        () -> this.minecraft.setScreen(new SettingsScreen(this, mod))));
                }
                y += ROW;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int old = scroll;
        scroll = (int) Math.max(0, Math.min(maxScroll(), scroll - verticalAmount * ROW));
        if (scroll != old) {
            this.rebuildWidgets();
        }
        return true;
    }

    @Override
    public void removed() {
        search = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Category[] cats = Category.values();
        long time = System.currentTimeMillis();
        for (int x = 0; x < this.width; x += 4) {
            g.fill(x, 0, x + 4, 3, rainbow(x / (double) this.width + time / 6000.0));
        }
        String hint = "Klick: an/aus   >: Einstellungen + Taste   Mausrad: scrollen   Tippen: suchen";
        g.drawString(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height - 10, 0xFFB8BEC9, false);
        String tip = null;
        g.enableScissor(0, listTop, this.width, this.height);
        for (int i = 0; i < cats.length; i++) {
            int x = x0 + i * (panelW + GAP);
            int col = cats[i].color;
            int y = listTop - scroll;
            for (Module m : visible(cats[i])) {
                if (y + ROW > listTop && y < this.height) {
                    boolean hover = mouseX >= x && mouseX < x + panelW && mouseY >= Math.max(y, listTop) && mouseY < y + ROW;
                    int bg = m.enabled ? alpha(col, hover ? 0xE0 : 0xC0) : (hover ? 0xE02A3040 : 0xD0161A24);
                    g.fill(x, y, x + panelW, y + ROW, bg);
                    g.fill(x, y, x + 2, y + ROW, col);
                    int txt = m.enabled ? 0xFF10131A : 0xFFD6DAE2;
                    g.drawString(this.font, m.name, x + 6, y + 4, txt, false);
                    if (m.bind >= 0) {
                        String k = Keys.name(m.bind);
                        g.drawString(this.font, k, x + panelW - 16 - this.font.width(k), y + 4, m.enabled ? 0xFF10131A : alpha(col, 0xFF), false);
                    }
                    g.drawString(this.font, ">", x + panelW - 10, y + 4, m.enabled ? 0xFF10131A : col, false);
                    if (hover) {
                        tip = m.desc;
                    }
                }
                y += ROW;
            }
        }
        g.disableScissor();
        for (int i = 0; i < cats.length; i++) {
            int x = x0 + i * (panelW + GAP);
            int col = cats[i].color;
            g.fill(x, TOP, x + panelW, TOP + HEAD, 0xF0101319);
            g.fill(x, TOP, x + panelW, TOP + 2, col);
            g.fill(x, TOP + HEAD - 1, x + panelW, TOP + HEAD, alpha(col, 0x90));
            int on = 0;
            for (Module m : visible(cats[i])) {
                if (m.enabled) {
                    on++;
                }
            }
            g.drawString(this.font, cats[i].label, x + 5, TOP + 6, col, true);
            String cnt = String.valueOf(on);
            g.drawString(this.font, cnt, x + panelW - 5 - this.font.width(cnt), TOP + 6, on > 0 ? 0xFFFFFFFF : 0xFF6C7380, false);
        }
        if (tip != null) {
            int w = this.font.width(tip);
            int tx = Math.max(2, Math.min(mouseX + 8, this.width - w - 6));
            g.fill(tx - 3, mouseY + 8, tx + w + 3, mouseY + 20, 0xF0000000);
            g.drawString(this.font, tip, tx, mouseY + 10, 0xFFFFFFFF, false);
        }
    }
}
