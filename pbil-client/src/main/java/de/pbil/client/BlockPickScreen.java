package de.pbil.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Alle Bloecke als Symbole zum Anklicken: gewaehlte leuchten gold und erscheinen im BlockESP. */
public class BlockPickScreen extends Screen {
    private static final int CELL = 20;
    private static final String[] SPECIAL = {"Alle", "Gewaehlt", "Erze"};

    private final Screen parent;
    private String filter = "Alle";
    private int scroll;
    private List<Block> shown = new ArrayList<>();
    private int cols, rows, gridX, gridY;
    private final List<int[]> chipRects = new ArrayList<>();
    private final List<String> chipNames = new ArrayList<>();

    public BlockPickScreen(Screen parent) {
        super(Component.literal("Bloecke waehlen"));
        this.parent = parent;
    }

    private boolean matches(Block b) {
        String path = BlockSel.id(b);
        path = path.substring(path.indexOf(':') + 1);
        switch (filter) {
            case "Alle":
                return true;
            case "Gewaehlt":
                return BlockSel.has(b);
            case "Erze":
                return path.endsWith("_ore") || path.equals("ancient_debris") || path.equals("spawner")
                    || path.equals("nether_gold_ore") || path.endsWith("_block") && (path.startsWith("raw_") || path.startsWith("diamond") || path.startsWith("netherite"));
            default:
                return path.startsWith(filter.toLowerCase(java.util.Locale.ROOT));
        }
    }

    @Override
    protected void init() {
        shown = new ArrayList<>();
        for (Block b : BlockSel.all()) {
            if (matches(b)) {
                shown.add(b);
            }
        }
        cols = Math.max(6, Math.min(18, (this.width - 30) / CELL));
        gridX = (this.width - cols * CELL) / 2;
        gridY = 66;
        rows = Math.max(1, (this.height - gridY - 30) / CELL);
        int maxScroll = Math.max(0, (shown.size() + cols - 1) / cols - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        chipRects.clear();
        chipNames.clear();
        List<String> chips = new ArrayList<>(List.of(SPECIAL));
        for (char c = 'A'; c <= 'Z'; c++) {
            chips.add(String.valueOf(c));
        }
        int x = gridX, y = 24;
        for (String c : chips) {
            int w = c.length() == 1 ? 18 : this.font.width(c) + 12;
            if (x + w > gridX + cols * CELL) {
                x = gridX;
                y += 18;
            }
            chipRects.add(new int[] {x, y, w, 16});
            chipNames.add(c);
            final String name = c;
            this.addRenderableWidget(ClickGui.hit(x, y, w, 16, () -> {
                filter = name;
                scroll = 0;
                this.rebuildWidgets();
            }));
            x += w + 2;
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int idx = (scroll + r) * cols + c;
                if (idx >= shown.size()) {
                    break;
                }
                final Block b = shown.get(idx);
                this.addRenderableWidget(ClickGui.hit(gridX + c * CELL, gridY + r * CELL, CELL, CELL, () -> BlockSel.toggle(b)));
            }
        }
        this.addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> this.onClose())
            .bounds(this.width / 2 - 50, this.height - 24, 100, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int old = scroll;
        int maxScroll = Math.max(0, (shown.size() + cols - 1) / cols - rows);
        scroll = (int) Math.max(0, Math.min(maxScroll, scroll - verticalAmount * 2));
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
        String title = "Bloecke fuers BlockESP waehlen  -  " + BlockSel.IDS.size() + " gewaehlt  -  Mausrad scrollt";
        g.drawString(this.font, title, (this.width - this.font.width(title)) / 2, 8, ClickGui.ACCENT, true);
        for (int i = 0; i < chipRects.size(); i++) {
            int[] r = chipRects.get(i);
            boolean on = chipNames.get(i).equals(filter);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], on ? 0xFFE0A526 : 0xD0181C25);
            String t = chipNames.get(i);
            g.drawString(this.font, t, r[0] + (r[2] - this.font.width(t)) / 2, r[1] + 4, on ? 0xFF15110A : 0xFFC4C9D2, false);
        }
        g.fill(gridX - 4, gridY - 4, gridX + cols * CELL + 4, gridY + rows * CELL + 4, 0xD00C0F14);
        Block hover = null;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int idx = (scroll + r) * cols + c;
                if (idx >= shown.size()) {
                    break;
                }
                Block b = shown.get(idx);
                int x = gridX + c * CELL, y = gridY + r * CELL;
                boolean sel = BlockSel.has(b);
                boolean over = mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
                if (over) {
                    hover = b;
                }
                if (sel) {
                    int col = BlockSel.color(b);
                    g.fill(x, y, x + CELL, y + CELL, (col & 0xFFFFFF) | 0x70000000);
                    g.fill(x, y, x + CELL, y + 1, col);
                    g.fill(x, y + CELL - 1, x + CELL, y + CELL, col);
                    g.fill(x, y, x + 1, y + CELL, col);
                    g.fill(x + CELL - 1, y, x + CELL, y + CELL, col);
                } else if (over) {
                    g.fill(x, y, x + CELL, y + CELL, 0x40FFFFFF);
                }
                g.renderItem(new ItemStack(b.asItem()), x + 2, y + 2);
            }
        }
        if (hover != null) {
            String t = hover.getName().getString() + (BlockSel.has(hover) ? "  (gewaehlt)" : "");
            int w = this.font.width(t);
            int tx = Math.max(2, Math.min(mouseX + 8, this.width - w - 6));
            g.fill(tx - 3, mouseY + 8, tx + w + 3, mouseY + 20, 0xF0000000);
            g.drawString(this.font, t, tx, mouseY + 10, 0xFFFFFFFF, false);
        }
    }
}
