package de.pbil.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Viele kleine HUD-, ESP-, Chat- und Hilfs-Module. */
final class ExtraModules {
    static void register(List<Module> l) {
        // HUD
        l.add(new Keystrokes());
        l.add(new TargetHud());
        l.add(new Line("Biome HUD", "Zeigt das Biom", () -> "Biom: " + biome()));
        l.add(new Line("Direction HUD", "Himmelsrichtung + Blickwinkel", () -> {
            return "Richtung: " + mc().player.getDirection().getName() + "  Yaw " + (int) Math.floor(wrap(mc().player.getYRot()))
                + "  Pitch " + (int) mc().player.getXRot();
        }));
        l.add(new Line("World Time HUD", "Tageszeit der Welt", () -> {
            long t = mc().level.getDayTime();
            long tod = Math.floorMod(t, 24000L);
            int h = (int) ((tod / 1000 + 6) % 24), m = (int) ((tod % 1000) * 60 / 1000);
            return String.format(Locale.ROOT, "Zeit: %02d:%02d  Tag %d", h, m, t / 24000L);
        }));
        l.add(new Line("Nether Coords", "Umrechnung Overworld <-> Nether (Portal-Rechner)", () -> {
            double x = mc().player.getX(), z = mc().player.getZ();
            boolean nether = mc().level.dimensionType().hasCeiling() && mc().level.dimensionType().minY() == 0 && mc().level.dimensionType().height() <= 256;
            return nether ? String.format(Locale.ROOT, "Overworld: X %d Z %d", (int) (x * 8), (int) (z * 8))
                : String.format(Locale.ROOT, "Nether: X %d Z %d", (int) (x / 8), (int) (z / 8));
        }));
        l.add(new Line("Entity Counter", "Anzahl Spieler / Monster / Items in der Naehe", () -> {
            int p = 0, m = 0, i = 0;
            for (Entity e : mc().level.entitiesForRendering()) {
                if (e instanceof Player && e != mc().player) {
                    p++;
                } else if (e instanceof net.minecraft.world.entity.monster.Monster) {
                    m++;
                } else if (e instanceof ItemEntity) {
                    i++;
                }
            }
            return "Spieler " + p + "  Monster " + m + "  Items " + i;
        }));
        l.add(new Line("Memory HUD", "Speicherverbrauch", () -> {
            Runtime r = Runtime.getRuntime();
            return "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB";
        }));
        l.add(new Line("Ping HUD", "Dein Ping", () -> "Ping: " + ping(mc().player) + " ms"));
        l.add(new Line("Session Stats", "Spielzeit und gelaufene Strecke", new Supplier<String>() {
            private final long start = System.currentTimeMillis();
            private double dist;
            private double lx = Double.NaN, lz;

            @Override
            public String get() {
                double x = mc().player.getX(), z = mc().player.getZ();
                if (!Double.isNaN(lx)) {
                    double d = Math.hypot(x - lx, z - lz);
                    if (d < 20) {
                        dist += d;
                    }
                }
                lx = x;
                lz = z;
                long s = (System.currentTimeMillis() - start) / 1000;
                return String.format(Locale.ROOT, "Session: %d:%02d  Strecke %d m", s / 60, s % 60, (int) dist);
            }
        }));
        l.add(new Graph("FPS Graph", "FPS-Verlauf", () -> mc().getFps(), 240, 0xFF5CE673));
        l.add(new Graph("Ping Graph", "Ping-Verlauf", () -> ping(mc().player), 300, 0xFF4DB8FF));
        l.add(new DeathCoords());
        l.add(new Notifications());
        l.add(new Profiles());
        // Render
        l.add(new ProjEsp("Pearl ESP", "Kasten um Enderperlen", Set.of("ender_pearl"), 0xFFB57BFF));
        l.add(new ProjEsp("Projectile ESP", "Kasten um Pfeile, Tridents, Feuerbaelle", Set.of("arrow", "spectral_arrow", "trident", "fireball", "small_fireball", "wind_charge"), 0xFFFF9F43));
        l.add(new Trails("Arrow Trails", "Spur hinter Pfeilen und Tridents", Set.of("arrow", "spectral_arrow", "trident"), 0xFFFFE04B));
        l.add(new Trails("Projectile Trails", "Spur hinter Perlen, Schneebaellen, Feuerbaellen", Set.of("ender_pearl", "snowball", "egg", "fireball", "small_fireball", "wind_charge", "potion", "splash_potion"), 0xFF4DB8FF));
        l.add(new TotemEsp());
        l.add(new RenderModules.BlockScanner("Bed ESP", "Kasten um Betten") {
            @Override
            boolean matches(BlockState s) {
                return s.getBlock() instanceof BedBlock;
            }

            @Override
            int color(BlockState s) {
                return 0xFFFF6FB5;
            }
        });
        l.add(new RenderModules.BlockScanner("Respawn Anchor ESP", "Kasten um Respawn Anchors") {
            @Override
            boolean matches(BlockState s) {
                return s.is(Blocks.RESPAWN_ANCHOR);
            }

            @Override
            int color(BlockState s) {
                return 0xFFD36BFF;
            }
        });
        l.add(new RenderModules.BlockScanner("Nether Portal ESP", "Kasten um Netherportale") {
            @Override
            boolean matches(BlockState s) {
                return s.is(Blocks.NETHER_PORTAL);
            }

            @Override
            int color(BlockState s) {
                return 0xFFB04BFF;
            }
        });
        l.add(new RenderModules.BlockScanner("Ore Highlight", "Alle Erze im Umkreis, jedes mit eigener Farbe") {
            @Override
            boolean matches(BlockState s) {
                String id = BlockSel.id(s.getBlock());
                return id.endsWith("_ore") || id.endsWith("ancient_debris");
            }

            @Override
            int color(BlockState s) {
                return BlockSel.color(s.getBlock());
            }
        });
        l.add(new StorageLabels());
        l.add(new ItemLabels());
        l.add(new DirectionArrows());
        l.add(new Waypoints());
        l.add(new LightLevel());
        l.add(new SpawnSphere());
        l.add(new ChunkBorders());
        l.add(new PlayerSkeleton());
        l.add(new InvisiblePlayers());
        l.add(new HeldItemEsp());
        l.add(new PlayerInfo());
        // Kampf / Freunde
        l.add(new FriendManager());
        // Chat
        l.add(new ChatTool("Chat Timestamps", "Uhrzeit vor jeder Chat-Nachricht"));
        l.add(new ChatTool("Chat Cleaner", "Blendet doppelte Nachrichten (Spam) aus"));
        l.add(new ChatTool("Message Filter", "Blendet Nachrichten mit Woertern aus config/pbil_filter.txt aus"));
        l.add(new ChatTool("Auto GG", "Schreibt gg, wenn ein Kill/Sieg mit deinem Namen im Chat steht"));
        l.add(new ChatTool("Auto Reply", "Antwortet auf Privatnachrichten (Text in config/pbil_autoreply.txt)"));
    }

    // ---------- Helfer ----------
    static net.minecraft.client.Minecraft mc() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    static String type(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
    }

    static double wrap(double deg) {
        deg = deg % 360;
        return deg < 0 ? deg + 360 : deg;
    }

    static int ping(Player p) {
        var c = mc().getConnection();
        if (c == null || p == null) {
            return 0;
        }
        var info = c.getPlayerInfo(p.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    static String biome() {
        return mc().level.getBiome(mc().player.blockPosition()).getRegisteredName().replace("minecraft:", "");
    }

    static Path cfg(String name) {
        return FabricLoader.getInstance().getConfigDir().resolve(name);
    }

    // ---------- HUD ----------
    static final class Line extends Module {
        private final Supplier<String> text;

        Line(String name, String desc, Supplier<String> text) {
            super(name, Category.CLIENT, desc);
            this.text = text;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Hud.line(g, text.get(), 0xFFE6E9F0);
        }
    }

    static final class Graph extends Module {
        private final Supplier<Integer> value;
        private final int max;
        private final int color;
        private final ArrayDeque<Integer> hist = new ArrayDeque<>();
        private int tick;

        Graph(String name, String desc, Supplier<Integer> value, int max, int color) {
            super(name, Category.CLIENT, desc);
            this.value = value;
            this.max = max;
            this.color = color;
        }

        @Override
        public void onTick() {
            if (tick++ % 5 == 0) {
                hist.addLast(value.get());
                while (hist.size() > 60) {
                    hist.removeFirst();
                }
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            int h = 30;
            int y = Hud.block(h + 10);
            int last = hist.isEmpty() ? 0 : hist.peekLast();
            g.drawString(mc().font, name + ": " + last, 4, y, color, true);
            int x = 4, base = y + 10 + h;
            g.fill(x - 1, y + 9, x + 121, base + 1, 0x90000000);
            for (int v : hist) {
                int bh = Math.max(1, Math.min(h, v * h / max));
                g.fill(x, base - bh, x + 2, base, color);
                x += 2;
            }
        }
    }

    static final class Keystrokes extends Module {
        Keystrokes() {
            super("Keystrokes", Category.CLIENT, "WASD, Leertaste und Maustasten als Tasten-Anzeige");
        }

        private void key(GuiGraphics g, int x, int y, int w, String t, boolean down) {
            g.fill(x, y, x + w, y + 16, down ? 0xE0E0A526 : 0x90000000);
            g.drawString(mc().font, t, x + (w - mc().font.width(t)) / 2, y + 4, down ? 0xFF10131A : 0xFFE6E9F0, false);
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            var o = mc().options;
            int y = Hud.block(52);
            key(g, 22, y, 16, "W", o.keyUp.isDown());
            key(g, 4, y + 18, 16, "A", o.keyLeft.isDown());
            key(g, 22, y + 18, 16, "S", o.keyDown.isDown());
            key(g, 40, y + 18, 16, "D", o.keyRight.isDown());
            key(g, 4, y + 36, 25, "LMB", o.keyAttack.isDown());
            key(g, 31, y + 36, 25, "RMB", o.keyUse.isDown());
        }
    }

    static final class TargetHud extends Module {
        private LivingEntity last;
        private int ttl;

        TargetHud() {
            super("Target HUD", Category.CLIENT, "Name, Leben und Ruestung des Ziels im Fadenkreuz");
        }

        @Override
        public void onTick() {
            if (mc().hitResult instanceof EntityHitResult r && r.getEntity() instanceof LivingEntity le) {
                last = le;
                ttl = 60;
            } else if (ttl-- <= 0) {
                last = null;
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (last == null || !last.isAlive()) {
                return;
            }
            int cx = mc().getWindow().getGuiScaledWidth() / 2 + 30, cy = mc().getWindow().getGuiScaledHeight() / 2 + 14;
            double frac = Math.max(0, Math.min(1, last.getHealth() / Math.max(1f, last.getMaxHealth())));
            int col = frac > 0.6 ? 0xFF3CE05A : frac > 0.3 ? 0xFFFFC832 : 0xFFFF3C3C;
            g.fill(cx, cy, cx + 120, cy + 34, 0xB0101319);
            g.fill(cx, cy, cx + 120, cy + 2, col);
            g.drawString(mc().font, last.getName().getString(), cx + 4, cy + 6, 0xFFFFFFFF, true);
            g.fill(cx + 4, cy + 18, cx + 116, cy + 24, 0xFF1A1E2A);
            g.fill(cx + 4, cy + 18, cx + 4 + (int) (112 * frac), cy + 24, col);
            g.drawString(mc().font, (int) Math.ceil(last.getHealth()) + " HP   Ruestung " + last.getArmorValue(), cx + 4, cy + 25, 0xFFB8BEC9, false);
        }
    }

    static final class DeathCoords extends Module {
        private String where;
        private boolean was;

        DeathCoords() {
            super("Death Coordinates", Category.CLIENT, "Merkt sich, wo du gestorben bist");
        }

        @Override
        public void onTick() {
            boolean dead = mc().player.getHealth() <= 0;
            if (dead && !was) {
                where = (int) mc().player.getX() + " " + (int) mc().player.getY() + " " + (int) mc().player.getZ();
                Util.say("Gestorben bei X Y Z: " + where);
            }
            was = dead;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (where != null) {
                Hud.line(g, "Tod: " + where, 0xFFFF6B6B);
            }
        }
    }

    static final class Notifications extends Module {
        private static final List<Object[]> MSGS = new ArrayList<>();
        private static Notifications inst;

        Notifications() {
            super("Notifications", Category.CLIENT, "Kurze Meldungen beim Ein-/Ausschalten von Modulen");
            inst = this;
            enabled = true;
        }

        static void push(String text, int color) {
            if (inst != null && inst.enabled && !text.startsWith("Notifications")) {
                MSGS.add(new Object[] {text, color, System.currentTimeMillis()});
                while (MSGS.size() > 5) {
                    MSGS.remove(0);
                }
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            long now = System.currentTimeMillis();
            MSGS.removeIf(o -> now - (Long) o[2] > 2500);
            int cx = mc().getWindow().getGuiScaledWidth() / 2;
            int y = 28;
            for (Object[] o : MSGS) {
                String t = (String) o[0];
                int w = mc().font.width(t);
                g.fill(cx - w / 2 - 6, y - 2, cx + w / 2 + 6, y + 11, 0xC0101319);
                g.fill(cx - w / 2 - 6, y - 2, cx - w / 2 - 4, y + 11, (Integer) o[1]);
                g.drawString(mc().font, t, cx - w / 2, y + 1, 0xFFFFFFFF, true);
                y += 15;
            }
        }
    }

    static final class Profiles extends Module {
        Profiles() {
            super("Module Profiles", Category.CLIENT, "3 Profile: alle Modul-Zustaende und Tasten speichern/laden");
            for (int i = 1; i <= 3; i++) {
                final int n = i;
                action("Profil " + n + " speichern", () -> copy(cfg("pbil_client.properties"), cfg("pbil_profile_" + n + ".properties"), false));
                action("Profil " + n + " laden", () -> copy(cfg("pbil_profile_" + n + ".properties"), cfg("pbil_client.properties"), true));
            }
        }

        private static void copy(Path from, Path to, boolean reload) {
            try {
                if (!reload) {
                    Config.save();
                }
                if (!Files.isRegularFile(from)) {
                    Util.say("Profil ist leer");
                    return;
                }
                Files.copy(from, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                if (reload) {
                    Config.load();
                }
                Util.say(reload ? "Profil geladen" : "Profil gespeichert");
            } catch (java.io.IOException e) {
                Util.say("Profil-Fehler: " + e.getMessage());
            }
        }
    }

    // ---------- Render ----------
    static final class ProjEsp extends Module {
        private final Set<String> types;
        private final int color;

        ProjEsp(String name, String desc, Set<String> types, int color) {
            super(name, Category.RENDER, desc);
            this.types = types;
            this.color = color;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            int n = 0;
            for (Entity e : Util.entities(x -> types.contains(type(x)))) {
                if (n++ > 40) {
                    break;
                }
                AABB bb = Util.smoothBox(e, pt).inflate(0.15);
                Draw.box3d(g, pr, bb, color);
                double[] p = pr.project(bb.getCenter().x, bb.maxY + 0.2, bb.getCenter().z);
                if (p != null) {
                    Draw.centered(g, name.replace(" ESP", "") + " " + (int) mc().player.distanceTo(e) + "m", p[0], p[1] - 10, color);
                }
            }
        }
    }

    static final class Trails extends Module {
        private final Set<String> types;
        private final int color;
        private final Map<Integer, ArrayDeque<Vec3>> hist = new HashMap<>();

        Trails(String name, String desc, Set<String> types, int color) {
            super(name, Category.RENDER, desc);
            this.types = types;
            this.color = color;
        }

        @Override
        public void onTick() {
            Set<Integer> alive = new HashSet<>();
            for (Entity e : Util.entities(x -> types.contains(type(x)))) {
                alive.add(e.getId());
                ArrayDeque<Vec3> d = hist.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
                if (d.isEmpty() || d.peekLast().distanceToSqr(e.position()) > 0.01) {
                    d.addLast(e.position());
                }
                while (d.size() > 60) {
                    d.removeFirst();
                }
            }
            hist.keySet().removeIf(k -> !alive.contains(k));
        }

        @Override
        public void onDisable() {
            hist.clear();
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (ArrayDeque<Vec3> d : hist.values()) {
                Vec3 prev = null;
                for (Vec3 v : d) {
                    if (prev != null) {
                        double[] s = pr.segment(prev.x, prev.y, prev.z, v.x, v.y, v.z);
                        if (s != null) {
                            Draw.line(g, s[0], s[1], s[2], s[3], color);
                        }
                    }
                    prev = v;
                }
            }
        }
    }

    static final class TotemEsp extends Module {
        TotemEsp() {
            super("Totem ESP", Category.RENDER, "Zeigt, ob Spieler einen Totem in der Hand haben (gruen) oder nicht (rot)");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isAlive())) {
                Player p = (Player) e;
                boolean has = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || p.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
                AABB bb = Util.smoothBox(e, pt);
                double[] t = pr.project((bb.minX + bb.maxX) / 2, bb.maxY + 0.9, (bb.minZ + bb.maxZ) / 2);
                if (t != null) {
                    Draw.centered(g, has ? "TOTEM" : "KEIN TOTEM", t[0], t[1], has ? 0xFF3CE05A : 0xFFFF3C3C);
                }
            }
        }
    }

    static final class StorageLabels extends RenderModules.BlockScanner {
        StorageLabels() {
            super("Storage Labels", "Beschriftung (Kiste, Fass, Shulker ...) ueber Lagerbloecken");
        }

        @Override
        boolean matches(BlockState s) {
            return RenderModules.isStorage(s);
        }

        @Override
        int color(BlockState s) {
            return 0xFFFFB347;
        }

        @Override
        void draw(GuiGraphics g, Proj pr, BlockPos p, BlockState s) {
            double[] c = pr.project(p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5);
            if (c != null) {
                Draw.centered(g, s.getBlock().getName().getString(), c[0], c[1], color(s));
            }
        }
    }

    static final class ItemLabels extends Module {
        ItemLabels() {
            super("Dropped Item Labels", Category.RENDER, "Name und Anzahl ueber herumliegenden Items");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            int n = 0;
            for (Entity e : Util.entities(x -> x instanceof ItemEntity)) {
                if (n++ > 40) {
                    break;
                }
                ItemEntity ie = (ItemEntity) e;
                double[] p = pr.project(e.getX(), e.getY() + 0.7, e.getZ());
                if (p != null) {
                    Draw.centered(g, ie.getItem().getHoverName().getString() + " x" + ie.getItem().getCount(), p[0], p[1], 0xFFFFE04B);
                }
            }
        }
    }

    static final class DirectionArrows extends Module {
        DirectionArrows() {
            super("Player Direction Arrows", Category.RENDER, "Pfeile um das Fadenkreuz, die zu Spielern zeigen");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            int cx = mc().getWindow().getGuiScaledWidth() / 2, cy = mc().getWindow().getGuiScaledHeight() / 2;
            double yaw = mc().player.getYRot();
            int n = 0;
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isAlive())) {
                if (n++ > 12) {
                    break;
                }
                double dx = e.getX() - mc().player.getX(), dz = e.getZ() - mc().player.getZ();
                double rel = Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
                int col = Friends.color(e.getName().getString(), 0xFFFF6B6B);
                for (int i = 0; i < 6; i++) {
                    int rr = 50 + i * 3;
                    int x = (int) (cx + Math.sin(rel) * rr), y = (int) (cy - Math.cos(rel) * rr);
                    g.fill(x - 2, y - 2, x + 2, y + 2, col);
                }
                int tx = (int) (cx + Math.sin(rel) * 74), ty = (int) (cy - Math.cos(rel) * 74);
                Draw.centered(g, e.getName().getString() + " " + (int) mc().player.distanceTo(e) + "m", tx, ty, col);
            }
        }
    }

    static final class Waypoints extends Module {
        private static final List<Object[]> LIST = new ArrayList<>();
        private static boolean loaded;

        Waypoints() {
            super("Waypoints", Category.RENDER, "Wegpunkte mit Lichtstrahl bis Bedrock");
            action("Waypoint hier setzen", () -> {
                LIST.add(new Object[] {"WP " + (LIST.size() + 1), mc().player.getX(), mc().player.getY(), mc().player.getZ()});
                save();
                Util.say("Waypoint gesetzt");
            });
            action("Letzten loeschen", () -> {
                if (!LIST.isEmpty()) {
                    LIST.remove(LIST.size() - 1);
                    save();
                }
            });
            action("Alle loeschen", () -> {
                LIST.clear();
                save();
            });
        }

        private static void save() {
            StringBuilder sb = new StringBuilder();
            for (Object[] o : LIST) {
                sb.append(o[0]).append('|').append(o[1]).append('|').append(o[2]).append('|').append(o[3]).append('\n');
            }
            try {
                Files.writeString(cfg("pbil_waypoints.txt"), sb.toString());
            } catch (java.io.IOException ignored) {
                // nicht kritisch
            }
        }

        private static void load() {
            loaded = true;
            try {
                Path f = cfg("pbil_waypoints.txt");
                if (Files.isRegularFile(f)) {
                    for (String line : Files.readAllLines(f)) {
                        String[] t = line.split("\\|");
                        if (t.length >= 4) {
                            LIST.add(new Object[] {t[0], Double.parseDouble(t[1]), Double.parseDouble(t[2]), Double.parseDouble(t[3])});
                        }
                    }
                }
            } catch (java.io.IOException | RuntimeException ignored) {
                // kaputte Datei ignorieren
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            if (!loaded) {
                load();
            }
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            int minY = mc().level.dimensionType().minY();
            int maxY = minY + mc().level.dimensionType().height();
            for (Object[] o : LIST) {
                double x = (Double) o[1], y = (Double) o[2], z = (Double) o[3];
                double[] s = pr.segment(x, minY, z, x, maxY, z);
                if (s != null) {
                    Draw.line(g, s[0], s[1], s[2], s[3], 0xFF4DB8FF);
                }
                double[] p = pr.project(x, y + 1.5, z);
                if (p != null) {
                    double d = Math.sqrt(mc().player.distanceToSqr(x, y, z));
                    Draw.centered(g, o[0] + "  " + (int) d + "m", p[0], p[1], 0xFF4DB8FF);
                }
            }
        }
    }

    static final class LightLevel extends Module {
        private List<BlockPos> dark = new ArrayList<>();
        private int tick;

        LightLevel() {
            super("Light Level Overlay", Category.RENDER, "Rote Felder dort, wo Monster spawnen koennen (Licht 0)");
        }

        @Override
        public void onTick() {
            if (tick++ % 10 != 0) {
                return;
            }
            List<BlockPos> out = new ArrayList<>();
            BlockPos c = mc().player.blockPosition();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    for (int y = -3; y <= 2; y++) {
                        m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                        BlockState here = mc().level.getBlockState(m);
                        if (!here.isAir()) {
                            continue;
                        }
                        BlockState below = mc().level.getBlockState(m.below());
                        if (below.isAir() || !below.getFluidState().isEmpty() || !below.canOcclude()) {
                            continue;
                        }
                        if (mc().level.getBrightness(LightLayer.BLOCK, m) == 0 && mc().level.getBrightness(LightLayer.SKY, m) < 8) {
                            out.add(m.immutable());
                            if (out.size() > 250) {
                                dark = out;
                                return;
                            }
                        }
                    }
                }
            }
            dark = out;
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (BlockPos p : dark) {
                Draw.box3d(g, pr, new AABB(p.getX() + 0.15, p.getY() + 0.02, p.getZ() + 0.15, p.getX() + 0.85, p.getY() + 0.04, p.getZ() + 0.85), 0xFFFF3B3B);
            }
        }
    }

    static final class SpawnSphere extends Module {
        private final Setting radius = num("Radius", 24, 8, 128, 8);

        SpawnSphere() {
            super("Spawn Sphere", Category.RENDER, "Ring um dich: Mobs spawnen erst ab 24 Bloecken Abstand (Standard 24)");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            double cx = mc().player.getX(), cy = mc().player.getY() + 0.05, cz = mc().player.getZ();
            double r = radius.get();
            int seg = 64;
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                double[] s = pr.segment(cx + Math.cos(a0) * r, cy, cz + Math.sin(a0) * r, cx + Math.cos(a1) * r, cy, cz + Math.sin(a1) * r);
                if (s != null) {
                    Draw.line(g, s[0], s[1], s[2], s[3], 0xFF5CE673);
                }
            }
        }
    }

    static final class ChunkBorders extends Module {
        ChunkBorders() {
            super("Chunk Borders", Category.RENDER, "Rand deines Chunks als Saeule bis Bedrock");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            int cx = Math.floorDiv((int) Math.floor(mc().player.getX()), 16) * 16;
            int cz = Math.floorDiv((int) Math.floor(mc().player.getZ()), 16) * 16;
            int minY = mc().level.dimensionType().minY();
            Draw.column(g, pr, cx, cz, cx + 16, cz + 16, minY, minY + mc().level.dimensionType().height(), 0xFFFFC53D);
        }
    }

    static final class PlayerSkeleton extends Module {
        PlayerSkeleton() {
            super("Player Skeleton", Category.RENDER, "Skelett-Linien an Spielern");
        }

        private static void bone(GuiGraphics g, Proj pr, double[] a, double[] b, int col) {
            double[] s = pr.segment(a[0], a[1], a[2], b[0], b[1], b[2]);
            if (s != null) {
                Draw.line(g, s[0], s[1], s[2], s[3], col);
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            int n = 0;
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isAlive())) {
                if (n++ > 20) {
                    break;
                }
                AABB bb = Util.smoothBox(e, pt);
                double x = (bb.minX + bb.maxX) / 2, z = (bb.minZ + bb.maxZ) / 2, y = bb.minY;
                double yaw = Math.toRadians(((LivingEntity) e).yBodyRot);
                double rx = Math.cos(yaw), rz = Math.sin(yaw);
                int col = Friends.color(e.getName().getString(), 0xFFFFFFFF);
                double[] head = {x, y + 1.65, z}, neck = {x, y + 1.4, z}, hip = {x, y + 0.7, z};
                double[] sl = {x + rx * 0.3, y + 1.35, z + rz * 0.3}, sr = {x - rx * 0.3, y + 1.35, z - rz * 0.3};
                double[] hl = {x + rx * 0.35, y + 0.7, z + rz * 0.35}, hr = {x - rx * 0.35, y + 0.7, z - rz * 0.35};
                double[] fl = {x + rx * 0.15, y, z + rz * 0.15}, fr = {x - rx * 0.15, y, z - rz * 0.15};
                bone(g, pr, head, neck, col);
                bone(g, pr, neck, hip, col);
                bone(g, pr, sl, sr, col);
                bone(g, pr, sl, hl, col);
                bone(g, pr, sr, hr, col);
                bone(g, pr, hip, fl, col);
                bone(g, pr, hip, fr, col);
            }
        }
    }

    static final class InvisiblePlayers extends Module {
        InvisiblePlayers() {
            super("Invisible Player Indicator", Category.RENDER, "Markiert unsichtbare Spieler");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isInvisible() && x.isAlive())) {
                AABB bb = Util.smoothBox(e, pt);
                Draw.box3d(g, pr, bb, 0xFFFF6FB5);
                double[] p = pr.project((bb.minX + bb.maxX) / 2, bb.maxY + 0.3, (bb.minZ + bb.maxZ) / 2);
                if (p != null) {
                    Draw.centered(g, "UNSICHTBAR " + e.getName().getString(), p[0], p[1] - 10, 0xFFFF6FB5);
                }
            }
        }
    }

    static final class HeldItemEsp extends Module {
        HeldItemEsp() {
            super("Held Item ESP", Category.RENDER, "Zeigt, was Spieler in der Hand halten");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isAlive())) {
                Player p = (Player) e;
                if (p.getMainHandItem().isEmpty()) {
                    continue;
                }
                AABB bb = Util.smoothBox(e, pt);
                double[] t = pr.project((bb.minX + bb.maxX) / 2, bb.maxY + 0.6, (bb.minZ + bb.maxZ) / 2);
                if (t != null) {
                    Draw.centered(g, p.getMainHandItem().getHoverName().getString(), t[0], t[1], 0xFFFFE04B);
                }
            }
        }
    }

    static final class PlayerInfo extends Module {
        private final Setting dist = bool("Abstand", true);
        private final Setting ping = bool("Ping", true);
        private final Setting armor = bool("Ruestung", true);

        PlayerInfo() {
            super("Player Info", Category.RENDER, "Abstand, Ping und Ruestung unter Spielern");
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Proj pr = Draw.proj(pt);
            if (pr == null) {
                return;
            }
            for (Entity e : Util.entities(x -> x instanceof Player && x != mc().player && x.isAlive())) {
                Player p = (Player) e;
                AABB bb = Util.smoothBox(e, pt);
                double[] t = pr.project((bb.minX + bb.maxX) / 2, bb.minY - 0.1, (bb.minZ + bb.maxZ) / 2);
                if (t == null) {
                    continue;
                }
                StringBuilder sb = new StringBuilder();
                if (dist.on()) {
                    sb.append((int) mc().player.distanceTo(e)).append("m  ");
                }
                if (ping.on()) {
                    sb.append(ping(p)).append("ms  ");
                }
                if (armor.on()) {
                    sb.append("R ").append(p.getArmorValue());
                }
                Draw.centered(g, sb.toString().trim(), t[0], t[1], 0xFFB8BEC9);
            }
        }
    }

    // ---------- Freunde / Feinde / Fokus ----------
    static final class Friends {
        static final Set<String> FRIENDS = new HashSet<>();
        static final Set<String> ENEMIES = new HashSet<>();
        static String focus = "";
        static boolean loaded;

        static int color(String name, int def) {
            if (!loaded) {
                load();
            }
            if (name.equals(focus)) {
                return 0xFFFF2BD6;
            }
            if (FRIENDS.contains(name)) {
                return 0xFF3CE05A;
            }
            if (ENEMIES.contains(name)) {
                return 0xFFFF9F43;
            }
            return def;
        }

        static void load() {
            loaded = true;
            try {
                Path f = cfg("pbil_friends.txt");
                if (Files.isRegularFile(f)) {
                    for (String line : Files.readAllLines(f)) {
                        if (line.startsWith("F ")) {
                            FRIENDS.add(line.substring(2).trim());
                        } else if (line.startsWith("E ")) {
                            ENEMIES.add(line.substring(2).trim());
                        }
                    }
                }
            } catch (java.io.IOException ignored) {
                // leer lassen
            }
        }

        static void save() {
            StringBuilder sb = new StringBuilder();
            FRIENDS.forEach(n -> sb.append("F ").append(n).append('\n'));
            ENEMIES.forEach(n -> sb.append("E ").append(n).append('\n'));
            try {
                Files.writeString(cfg("pbil_friends.txt"), sb.toString());
            } catch (java.io.IOException ignored) {
                // nicht kritisch
            }
        }
    }

    static final class FriendManager extends Module {
        FriendManager() {
            super("Friends / Enemies", Category.COMBAT, "Freund (gruen), Feind (orange), Fokus (pink) - Spieler im Fadenkreuz");
            action("Freund an/aus (Spieler im Fadenkreuz)", () -> flip(Friends.FRIENDS, "Freund"));
            action("Feind an/aus (Spieler im Fadenkreuz)", () -> flip(Friends.ENEMIES, "Feind"));
            action("Fokus an/aus (Spieler im Fadenkreuz)", () -> {
                Player p = looked();
                if (p != null) {
                    Friends.focus = p.getName().getString().equals(Friends.focus) ? "" : p.getName().getString();
                    Util.say("Fokus: " + (Friends.focus.isEmpty() ? "keiner" : Friends.focus));
                }
            });
            action("Alle Listen leeren", () -> {
                Friends.FRIENDS.clear();
                Friends.ENEMIES.clear();
                Friends.focus = "";
                Friends.save();
            });
        }

        private static Player looked() {
            if (mc().hitResult instanceof EntityHitResult r && r.getEntity() instanceof Player p) {
                return p;
            }
            Entity n = Util.nearest(e -> e instanceof Player, 12);
            return n instanceof Player p ? p : null;
        }

        private static void flip(Set<String> set, String label) {
            Friends.load();
            Player p = looked();
            if (p == null) {
                Util.say("Kein Spieler im Fadenkreuz");
                return;
            }
            String n = p.getName().getString();
            if (!set.remove(n)) {
                set.add(n);
                (set == Friends.FRIENDS ? Friends.ENEMIES : Friends.FRIENDS).remove(n);
                Util.say(n + " ist jetzt " + label);
            } else {
                Util.say(n + " ist kein " + label + " mehr");
            }
            Friends.save();
        }
    }

    // ---------- Chat ----------
    static final class ChatTool extends Module {
        ChatTool(String name, String desc) {
            super(name, Category.MISC, desc);
        }
    }

    private static String lastMsg = "";
    private static long lastMsgTime;
    private static long lastGg;
    private static long lastReply;

    private static boolean on(String name) {
        Module m = Modules.find(name);
        return m != null && m.enabled;
    }

    private static List<String> lines(String file, String def) {
        try {
            Path f = cfg(file);
            if (!Files.isRegularFile(f)) {
                Files.writeString(f, def);
            }
            List<String> out = new ArrayList<>();
            for (String s : Files.readAllLines(f)) {
                if (!s.isBlank()) {
                    out.add(s.trim());
                }
            }
            return out;
        } catch (java.io.IOException e) {
            return new ArrayList<>();
        }
    }

    /** Wird fuer jede eingehende Chat-/Systemnachricht aufgerufen; false = Nachricht verwerfen. */
    static boolean onChat(Component msg, boolean overlay) {
        if (overlay || mc().player == null) {
            return true;
        }
        String text = msg.getString();
        String low = text.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        if (on("Message Filter")) {
            for (String w : lines("pbil_filter.txt", "discord.gg\nhttp://\nhttps://\nwww.\n")) {
                if (low.contains(w.toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }
        }
        if (on("Chat Cleaner")) {
            if (text.equals(lastMsg) && now - lastMsgTime < 8000) {
                lastMsgTime = now;
                return false;
            }
        }
        lastMsg = text;
        lastMsgTime = now;
        String me = mc().player.getName().getString().toLowerCase(Locale.ROOT);
        if (on("Auto GG") && now - lastGg > 6000 && low.contains(me)
            && (low.contains("slain") || low.contains("killed") || low.contains("eliminated") || low.contains("defeated") || low.contains("won"))) {
            lastGg = now;
            mc().execute(() -> {
                if (mc().player != null) {
                    mc().player.connection.sendChat("gg");
                }
            });
        }
        if (on("Auto Reply") && now - lastReply > 15000
            && (low.contains("whispers to you") || low.contains("-> me") || low.contains("fluestert dir") || low.contains("flüstert dir"))) {
            lastReply = now;
            List<String> r = lines("pbil_autoreply.txt", "bin gerade AFK, melde mich gleich\n");
            if (!r.isEmpty()) {
                mc().execute(() -> {
                    if (mc().player != null) {
                        mc().player.connection.sendChat(r.get(0));
                    }
                });
            }
        }
        if (on("Chat Timestamps")) {
            String t = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            mc().gui.getChat().addMessage(Component.literal("[" + t + "] ").withStyle(ChatFormatting.GRAY).append(msg));
            return false;
        }
        return true;
    }

    static void hookChat() {
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> onChat(message, overlay));
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ALLOW_CHAT.register(
            (message, signed, sender, params, ts) -> onChat(message, false));
    }

    private ExtraModules() {
    }
}
