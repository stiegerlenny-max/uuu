package de.pbil.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.chunk.LevelChunk;

/** Base-Suche: zaehlt Block-Entities (Kisten, Spawner, Ofen ...) pro geladenem Chunk. */
final class BaseModules {
    static void register(List<Module> list) {
        list.add(new ChunkScanner());
        list.add(new SusChunkFinder());
    }

    abstract static class ChunkList extends Module {
        private final Setting chunks = num("Chunk-Radius", 8, 2, 16, 1);
        final Setting min;
        private final Setting world = bool("Saeule in der Welt", true);
        private List<String> lines = new ArrayList<>();
        private List<int[]> cols = new ArrayList<>();
        private int ticks;

        ChunkList(String name, String desc, double defaultMin) {
            super(name, Category.BASE, desc);
            this.min = num("Mindestens", defaultMin, 1, 200, 1);
        }

        abstract int count(LevelChunk chunk);

        @Override
        public void onTick() {
            if (ticks++ % 20 != 0) {
                return;
            }
            record Hit(int cx, int cz, int n) {
            }
            List<Hit> hits = new ArrayList<>();
            int cx0 = mc.player.getBlockX() >> 4;
            int cz0 = mc.player.getBlockZ() >> 4;
            int r = chunks.asInt();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    LevelChunk ch = mc.level.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
                    if (ch == null) {
                        continue;
                    }
                    int n = count(ch);
                    if (n >= min.get()) {
                        hits.add(new Hit(cx0 + dx, cz0 + dz, n));
                    }
                }
            }
            hits.sort(Comparator.comparingInt((Hit h) -> -h.n()));
            List<String> out = new ArrayList<>();
            for (int i = 0; i < Math.min(8, hits.size()); i++) {
                Hit h = hits.get(i);
                out.add(String.format(java.util.Locale.ROOT, "Chunk %d %d  (X %d Z %d)  %d Bloecke", h.cx(), h.cz(), h.cx() * 16 + 8, h.cz() * 16 + 8, h.n()));
            }
            lines = out;
            cols = new ArrayList<>();
            for (int i = 0; i < Math.min(8, hits.size()); i++) {
                cols.add(new int[] {hits.get(i).cx(), hits.get(i).cz(), hits.get(i).n()});
            }
        }

        @Override
        public void onDisable() {
            lines = new ArrayList<>();
            cols = new ArrayList<>();
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (lines.isEmpty()) {
                return;
            }
            Proj pr = world.on() ? Draw.proj(pt) : null;
            if (pr != null) {
                int minY = mc.level.dimensionType().minY();
                int maxY = minY + mc.level.dimensionType().height();
                for (int[] c : cols) {
                    int col = c[2] >= min.get() * 3 ? 0xFFFF3B3B : c[2] >= min.get() * 2 ? 0xFFFF9F43 : 0xFFFFE04B;
                    Draw.column(g, pr, c[0] * 16, c[1] * 16, c[0] * 16 + 16, c[1] * 16 + 16, minY, maxY, col);
                    double[] p = pr.project(c[0] * 16 + 8, mc.player.getEyeY(), c[1] * 16 + 8);
                    if (p != null) {
                        Draw.centered(g, c[2] + " Bloecke", p[0], p[1], col);
                    }
                }
            }
            int y = mc.getWindow().getGuiScaledHeight() / 2 + 60;
            g.drawString(mc.font, name, 4, y, ClickGui.ACCENT, true);
            for (String s : lines) {
                y += 10;
                g.drawString(mc.font, s, 4, y, 0xFFFFFFFF, true);
            }
        }
    }

    static final class ChunkScanner extends ChunkList {
        ChunkScanner() {
            super("Chunk Scanner", "Chunks mit vielen Block-Entities: Liste + Saeule bis Bedrock", 4);
        }

        @Override
        int count(LevelChunk chunk) {
            return chunk.getBlockEntities().size();
        }
    }

    static final class SusChunkFinder extends ChunkList {
        SusChunkFinder() {
            super("Sus Chunk Finder", "Chunks mit vielen Lagerbloecken (Basen): rote Saeule bis Bedrock + Liste", 4);
        }

        @Override
        int count(LevelChunk chunk) {
            int n = 0;
            for (var be : chunk.getBlockEntities().values()) {
                if (RenderModules.isStorage(be.getBlockState())) {
                    n++;
                }
            }
            return n;
        }
    }

    private BaseModules() {
    }
}
