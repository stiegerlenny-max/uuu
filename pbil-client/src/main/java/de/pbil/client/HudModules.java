package de.pbil.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class HudModules {
    static void register(List<Module> list) {
        list.add(new HudStyle());
        list.add(new Watermark());
        list.add(new ModuleList());
        list.add(new Coordinates());
        list.add(new ArmorHud());
        list.add(new PvpInfo());
        list.add(new SpeedHud());
    }

    static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Util.mc().font, s, x, y, color, true);
    }

    /** Gemeinsamer HUD-Stil: 1 Regenbogen, 2 Kategorie-Farben, 3 Gold, 4 Minimal (weiss), 5 Neon-Cyan. */
    static final class HudStyle extends Module {
        static final Setting STYLE = Setting.num("Stil (1-5)", 2, 1, 5, 1);
        static final Setting BG = Setting.bool("Hintergrund", true);
        static final Setting BAR = Setting.bool("Farbleiste", true);

        HudStyle() {
            super("HUD Stil", Category.CLIENT, "Stil fuer Watermark und Modulliste: 1 Regenbogen, 2 Kategorie, 3 Gold, 4 Minimal, 5 Neon");
            settings.add(STYLE);
            settings.add(BG);
            settings.add(BAR);
            enabled = true;
        }

        static int color(int index, Category c) {
            switch (STYLE.asInt()) {
                case 1:
                    return ClickGui.rainbow(System.currentTimeMillis() / 3000.0 + index * 0.06);
                case 3:
                    return 0xFFE0A526;
                case 4:
                    return 0xFFFFFFFF;
                case 5:
                    return 0xFF3BF0FF;
                default:
                    return c != null ? c.color : 0xFFE0A526;
            }
        }
    }

    static final class Watermark extends Module {
        Watermark() {
            super("Watermark", Category.CLIENT, "Zeigt \"Pbil Client\" oben links");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            String t = "Pbil Client";
            int x = 4;
            long now = System.currentTimeMillis();
            for (int i = 0; i < t.length(); i++) {
                String ch = t.substring(i, i + 1);
                text(g, ch, x, 4, HudStyle.STYLE.asInt() == 2 ? ClickGui.rainbow(now / 3000.0 + i * 0.07) : HudStyle.color(i, null));
                x += mc.font.width(ch);
            }
        }
    }

    static final class ModuleList extends Module {
        ModuleList() {
            super("ModuleList", Category.CLIENT, "Liste der aktiven Module oben rechts");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            List<Module> names = new ArrayList<>();
            for (Module m : Modules.all()) {
                if (m.enabled && m.category != Category.CLIENT) {
                    names.add(m);
                }
            }
            names.sort(Comparator.comparingInt((Module s) -> -mc.font.width(s.name)));
            int sw = mc.getWindow().getGuiScaledWidth();
            int y = 4;
            int idx = 0;
            for (Module m : names) {
                String n = m.name;
                int w = mc.font.width(n);
                int col = HudStyle.color(idx++, m.category);
                if (HudStyle.BG.on()) {
                    g.fill(sw - w - 7, y - 1, sw - 3, y + 9, 0x80000000);
                }
                if (HudStyle.BAR.on()) {
                    g.fill(sw - 3, y - 1, sw - 1, y + 9, col);
                }
                text(g, n, sw - w - 5, y, col);
                y += 10;
            }
        }
    }

    static final class Coordinates extends Module {
        Coordinates() {
            super("Coordinates", Category.CLIENT, "Koordinaten und Blickrichtung unten rechts");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            String s = String.format(java.util.Locale.ROOT, "XYZ %.1f / %.1f / %.1f  %s",
                mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getDirection().getName());
            int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
            text(g, s, sw - mc.font.width(s) - 4, sh - 12, 0xFFFFFFFF);
        }
    }

    static final class ArmorHud extends Module {
        ArmorHud() {
            super("ArmorHUD", Category.CLIENT, "Ruestung mit Haltbarkeit links in der Mitte");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int y = mc.getWindow().getGuiScaledHeight() / 2 - 38;
            for (EquipmentSlot s : slots) {
                ItemStack st = mc.player.getItemBySlot(s);
                if (!st.isEmpty()) {
                    g.renderItem(st, 4, y);
                    if (st.getMaxDamage() > 0) {
                        int pct = 100 * (st.getMaxDamage() - st.getDamageValue()) / st.getMaxDamage();
                        int c = pct > 60 ? 0xFF3CE05A : pct > 30 ? 0xFFFFC832 : 0xFFFF3C3C;
                        text(g, pct + "%", 24, y + 4, c);
                    }
                }
                y += 20;
            }
        }
    }

    static final class PvpInfo extends Module {
        PvpInfo() {
            super("PvPInfo", Category.CLIENT, "Anzahl Totems, Crystals, Obsidian und Goldaepfel");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            int y = 16;
            String[] names = {"Totems", "Crystals", "Obsidian", "Gapples"};
            int[] counts = {Util.count(Items.TOTEM_OF_UNDYING), Util.count(Items.END_CRYSTAL),
                Util.count(Items.OBSIDIAN), Util.count(Items.GOLDEN_APPLE) + Util.count(Items.ENCHANTED_GOLDEN_APPLE)};
            for (int i = 0; i < names.length; i++) {
                text(g, names[i] + ": " + counts[i], 4, y, counts[i] == 0 ? 0xFFFF6B6B : 0xFFFFFFFF);
                y += 10;
            }
        }
    }

    static final class SpeedHud extends Module {
        private double lastX, lastZ;
        private double bps;

        SpeedHud() {
            super("Speed (BPS)", Category.CLIENT, "Geschwindigkeit in Bloecken pro Sekunde");
        }

        @Override
        public void onTick() {
            double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
            bps = bps * 0.7 + Math.sqrt(dx * dx + dz * dz) * 20 * 0.3;
            lastX = mc.player.getX();
            lastZ = mc.player.getZ();
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            String s = String.format(java.util.Locale.ROOT, "%.1f b/s", bps);
            int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
            text(g, s, sw - mc.font.width(s) - 4, sh - 22, 0xFFC4C9D2);
        }
    }

    private HudModules() {
    }
}
