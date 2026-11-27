package de.pbil.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** Die Bloecke, die das BlockESP anzeigen soll (frei waehlbar, wird gespeichert). */
final class BlockSel {
    static final Set<String> IDS = new LinkedHashSet<>(List.of(
        "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore", "minecraft:ancient_debris", "minecraft:spawner"));

    private static Set<Block> cache;
    private static List<Block> all;

    static String id(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).toString();
    }

    static boolean has(Block b) {
        if (cache == null) {
            Set<Block> c = new HashSet<>();
            for (Block x : BuiltInRegistries.BLOCK) {
                if (IDS.contains(id(x))) {
                    c.add(x);
                }
            }
            cache = c;
        }
        return cache.contains(b);
    }

    static void toggle(Block b) {
        String i = id(b);
        if (!IDS.remove(i)) {
            IDS.add(i);
        }
        cache = null;
        Config.save();
    }

    /** Alle Bloecke, die ein Item haben, nach Namen sortiert. */
    static synchronized List<Block> all() {
        if (all == null) {
            List<Block> l = new ArrayList<>();
            for (Block b : BuiltInRegistries.BLOCK) {
                if (b.asItem() != Items.AIR) {
                    l.add(b);
                }
            }
            l.sort((a, b) -> id(a).compareTo(id(b)));
            all = l;
        }
        return all;
    }

    /** Jedem Block seine eigene kraeftige Farbe geben (aus dem Namen berechnet). */
    static int color(Block b) {
        int h = Math.abs(id(b).hashCode() % 360);
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(h / 360f, 0.75f, 1f) & 0xFFFFFF);
    }

    private BlockSel() {
    }
}
