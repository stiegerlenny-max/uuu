package de.pbil.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class MinerModules {
    static void register(List<Module> list) {
        list.add(new OreMiner());
    }

    /** Sucht das naechste Erz, graebt einen Tunnel dorthin (alles, was im Weg ist) und baut es ab. */
    static final class OreMiner extends Module {
        private final Setting radius = num("Suchradius", 24, 8, 48, 4);
        private final Setting all = bool("Alle Erze (sonst nur BlockESP-Auswahl)", true);
        private final Setting safe = bool("Lava/Wasser meiden", true);
        private final Setting reach = num("Reichweite", 4.0, 3.0, 5.0, 0.5);
        private final Set<BlockPos> skip = new HashSet<>();
        private BlockPos target;
        private BlockPos breaking;
        private int scanWait;
        private int age;
        private String status = "";

        OreMiner() {
            super("Ore Miner", Category.DONUT, "Laeuft/graebt automatisch zu Erzen und baut sie ab (Spitzhacke in die Hotbar)");
        }

        private boolean isOre(BlockState s) {
            if (all.on()) {
                String id = BlockSel.id(s.getBlock());
                return id.endsWith("_ore") || id.endsWith("ancient_debris");
            }
            return BlockSel.has(s.getBlock());
        }

        private boolean danger(BlockPos p) {
            for (Direction d : Direction.values()) {
                if (!mc.level.getFluidState(p.relative(d)).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        private void walk(boolean on) {
            mc.options.keyUp.setDown(on);
        }

        private void pickaxe() {
            for (int i = 0; i < 9; i++) {
                ItemStack st = mc.player.getInventory().getItem(i);
                if (!st.isEmpty() && BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().endsWith("_pickaxe")) {
                    mc.player.getInventory().setSelectedSlot(i);
                    return;
                }
            }
        }

        @Override
        public void onTick() {
            if (mc.screen != null) {
                walk(false);
                return;
            }
            if (target != null && (!isOre(mc.level.getBlockState(target)) || ++age > 1200)) {
                if (age > 1200) {
                    skip.add(target);
                }
                target = null;
                breaking = null;
            }
            if (target == null) {
                walk(false);
                if (scanWait-- > 0) {
                    return;
                }
                scanWait = 10;
                int r = radius.asInt();
                BlockPos best = null;
                double bd = Double.MAX_VALUE;
                for (BlockPos p : Util.scan(r, r, this::isOre, 400)) {
                    if (skip.contains(p) || (safe.on() && danger(p))) {
                        continue;
                    }
                    double d = p.distSqr(mc.player.blockPosition());
                    if (d < bd) {
                        bd = d;
                        best = p;
                    }
                }
                target = best;
                age = 0;
                status = best == null ? "kein Erz in der Naehe" : "Ziel X " + best.getX() + " Y " + best.getY() + " Z " + best.getZ();
                return;
            }
            Vec3 eye = mc.player.getEyePosition();
            Vec3 tc = Vec3.atCenterOf(target);
            BlockHitResult hit = mc.level.clip(new ClipContext(eye, tc, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            BlockPos mine = hit.getBlockPos();
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                mine = target;
            }
            if (safe.on() && danger(mine)) {
                skip.add(target);
                target = null;
                breaking = null;
                walk(false);
                return;
            }
            double dist = eye.distanceTo(Vec3.atCenterOf(mine));
            if (dist <= reach.get()) {
                walk(false);
                Util.face(Vec3.atCenterOf(mine));
                pickaxe();
                Direction dir = hit.getDirection();
                if (!mine.equals(breaking)) {
                    breaking = mine;
                    mc.gameMode.startDestroyBlock(mine, dir);
                } else {
                    mc.gameMode.continueDestroyBlock(mine, dir);
                }
                mc.player.swing(InteractionHand.MAIN_HAND);
                return;
            }
            // zu weit weg: hinlaufen
            Util.face(new Vec3(tc.x, mc.player.getEyeY(), tc.z));
            walk(true);
            if (mc.player.onGround() && (mc.player.horizontalCollision || tc.y > mc.player.getY() + 1.5)) {
                mc.player.jumpFromGround();
            }
        }

        @Override
        public void onDisable() {
            target = null;
            breaking = null;
            skip.clear();
            if (mc.player != null) {
                walk(false);
                mc.gameMode.stopDestroyBlock();
            }
        }

        @Override
        public void onRender(GuiGraphics g, float pt) {
            Hud.line(g, "Ore Miner: " + status, Category.DONUT.color);
        }
    }

    private MinerModules() {
    }
}
