package de.pbil.client;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Liste aller Plaene im Ordner config/pbil_schematics: anklicken = auswaehlen. */
public class SchematicScreen extends Screen {
    private static final int ROW = 20;
    private final Screen parent;
    private final Consumer<String> pick;
    private List<String> files;
    private int scroll;
    private int x0, w, y0, rows;

    public SchematicScreen(Screen parent, Consumer<String> pick) {
        super(Component.literal("Plan waehlen"));
        this.parent = parent;
        this.pick = pick;
    }

    @Override
    protected void init() {
        files = DonutModules.SchematicBuilder.planFiles();
        w = Math.min(300, this.width - 20);
        x0 = (this.width - w) / 2;
        y0 = 40;
        rows = Math.max(1, (this.height - y0 - 40) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, files.size() - rows)));
        for (int r = 0; r < rows && scroll + r < files.size(); r++) {
            final String f = files.get(scroll + r);
            this.addRenderableWidget(ClickGui.hit(x0, y0 + r * ROW, w, ROW - 2, () -> {
                pick.accept(f);
                this.onClose();
            }));
        }
        this.addRenderableWidget(Button.builder(Component.literal("Zurueck"), b -> this.onClose())
            .bounds(this.width / 2 - 50, this.height - 28, 100, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hx, double vy) {
        int old = scroll;
        scroll = (int) Math.max(0, Math.min(Math.max(0, files.size() - rows), scroll - vy));
        if (scroll != old) {
            this.rebuildWidgets();
        }
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int col = Category.DONUT.color;
        String t = "Plan waehlen  (Ordner: config/pbil_schematics)";
        g.drawString(this.font, t, (this.width - this.font.width(t)) / 2, 14, col, true);
        if (files.isEmpty()) {
            g.drawString(this.font, "Keine .txt-Plaene gefunden", x0, y0, 0xFFB8BEC9, false);
        }
        for (int r = 0; r < rows && scroll + r < files.size(); r++) {
            String f = files.get(scroll + r);
            int y = y0 + r * ROW;
            boolean sel = f.equals(DonutModules.SchematicBuilder.selected);
            boolean over = mouseX >= x0 && mouseX < x0 + w && mouseY >= y && mouseY < y + ROW - 2;
            g.fill(x0, y, x0 + w, y + ROW - 2, sel ? ClickGui.alpha(col, 0xD0) : over ? 0xE02A3040 : 0xD0161A24);
            g.fill(x0, y, x0 + 2, y + ROW - 2, col);
            g.drawString(this.font, f, x0 + 8, y + 5, sel ? 0xFF10131A : 0xFFE6E9F0, false);
        }
    }
}
