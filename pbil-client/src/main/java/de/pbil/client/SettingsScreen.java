package de.pbil.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Einstellungen eines Moduls: Taste belegen, Schalter, Zahlen (- / +), Aktionen. */
public class SettingsScreen extends Screen {
    private static final int ROW = 22;

    private final Screen parent;
    private final Module module;
    private boolean listening;
    private int panelW;
    private int panelX;
    private int panelY;

    public SettingsScreen(Screen parent, Module module) {
        super(Component.literal(module.name));
        this.parent = parent;
        this.module = module;
    }

    private int rows() {
        return 1 + module.settings.size() + module.actions.size();
    }

    @Override
    protected void init() {
        panelW = Math.min(260, this.width - 20);
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(10, (this.height - (rows() * ROW + 70)) / 2);
        int y = panelY + 34;
        // Tastenbelegung
        this.addRenderableWidget(ClickGui.hit(panelX + panelW - 110, y, 100, 18, () -> listening = !listening));
        y += ROW;
        for (Setting s : module.settings) {
            final Setting st = s;
            if (s.isBool) {
                this.addRenderableWidget(ClickGui.hit(panelX + panelW - 70, y, 60, 18, () -> {
                    st.change(1);
                    Config.save();
                }));
            } else {
                this.addRenderableWidget(ClickGui.hit(panelX + panelW - 110, y, 18, 18, () -> {
                    st.change(-1);
                    Config.save();
                }));
                this.addRenderableWidget(ClickGui.hit(panelX + panelW - 28, y, 18, 18, () -> {
                    st.change(1);
                    Config.save();
                }));
            }
            y += ROW;
        }
        for (Module.Action a : module.actions) {
            final Module.Action act = a;
            this.addRenderableWidget(ClickGui.hit(panelX + 6, y, panelW - 12, 18, act.run()));
            y += ROW;
        }
        this.addRenderableWidget(Button.builder(Component.literal("Zurueck"), b -> this.onClose())
            .bounds(panelX + panelW / 2 - 50, y + 6, 100, 20).build());
    }

    @Override
    public void tick() {
        if (listening) {
            int k = Keys.firstPressed();
            if (k >= 0) {
                module.bind = (k == 259 || k == 261) ? -1 : k; // Backspace / Entf loescht die Taste
                listening = false;
                Config.save();
            }
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void pill(GuiGraphics g, int x, int y, int w, int h, int color, String text, boolean on) {
        g.fill(x, y, x + w, y + h, on ? ClickGui.alpha(color, 0xE0) : 0xE0222735);
        g.fill(x, y, x + w, y + 1, color);
        g.drawString(this.font, text, x + (w - this.font.width(text)) / 2, y + 5, on ? 0xFF10131A : 0xFFE6E9F0, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int col = module.category.color;
        int h = rows() * ROW + 70;
        g.fill(panelX - 4, panelY - 4, panelX + panelW + 4, panelY + h, 0xF00E1117);
        g.fill(panelX - 4, panelY - 4, panelX + panelW + 4, panelY - 1, col);
        g.drawString(this.font, module.name, panelX + 4, panelY + 4, col, true);
        g.drawString(this.font, module.desc.length() > 44 ? module.desc.substring(0, 44) + "..." : module.desc,
            panelX + 4, panelY + 16, 0xFF8E95A3, false);
        g.fill(panelX - 4, panelY + 28, panelX + panelW + 4, panelY + 29, ClickGui.alpha(col, 0x80));
        int y = panelY + 34;
        g.drawString(this.font, "Taste", panelX + 6, y + 5, 0xFFD6DAE2, false);
        pill(g, panelX + panelW - 110, y, 100, 18, col, listening ? "druecke eine Taste..." : Keys.name(module.bind), module.bind >= 0 || listening);
        y += ROW;
        for (Setting s : module.settings) {
            g.drawString(this.font, s.name, panelX + 6, y + 5, 0xFFD6DAE2, false);
            if (s.isBool) {
                pill(g, panelX + panelW - 70, y, 60, 18, s.b ? 0xFF5CE673 : 0xFFFF5C6C, s.display(), s.b);
            } else {
                pill(g, panelX + panelW - 110, y, 18, 18, col, "-", false);
                pill(g, panelX + panelW - 28, y, 18, 18, col, "+", false);
                int bx = panelX + panelW - 88, bw = 56;
                g.fill(bx, y + 3, bx + bw, y + 15, 0xFF1A1E2A);
                double frac = s.max > s.min ? (s.v - s.min) / (s.max - s.min) : 0;
                g.fill(bx, y + 3, bx + (int) (bw * frac), y + 15, ClickGui.alpha(col, 0xB0));
                String v = s.display();
                g.drawString(this.font, v, bx + (bw - this.font.width(v)) / 2, y + 5, 0xFFFFFFFF, true);
            }
            y += ROW;
        }
        for (Module.Action a : module.actions) {
            pill(g, panelX + 6, y, panelW - 12, 18, col, a.label(), true);
            y += ROW;
        }
        String foot = "Backspace/Entf beim Belegen = Taste loeschen";
        g.drawString(this.font, foot, panelX + 4, y + 32, 0xFF6C7380, false);
    }
}
