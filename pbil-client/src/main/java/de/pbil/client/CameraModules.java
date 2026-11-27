package de.pbil.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Freecam und Freelook ueber eine eigene Kamera-Entity (nicht in der Welt, nur als Kamera gesetzt).
 * Die Mausbewegung wird der Kamera gegeben, der Spieler behaelt seine Blickrichtung.
 */
final class CameraModules {
    static void register(List<Module> list) {
        list.add(new Freecam());
        list.add(new Freelook());
    }

    abstract static class CamBase extends Module {
        Entity cam;
        double x, y, z;
        float yaw, pitch, savedYaw, savedPitch;
        long last;
        private final String other;

        CamBase(String name, String other, String desc) {
            super(name, Category.RENDER, desc);
            this.other = other;
        }

        abstract void move(double dt, float partial);

        @Override
        public void onEnable() {
            LocalPlayer p = mc.player;
            if (p == null || mc.level == null) {
                return;
            }
            Module o = Modules.find(other);
            if (o != null && o.enabled) {
                o.setEnabled(false);
            }
            Vec3 e = p.getEyePosition();
            x = e.x;
            y = e.y;
            z = e.z;
            yaw = savedYaw = p.getYRot();
            pitch = savedPitch = p.getXRot();
            last = System.nanoTime();
            make();
            place();
        }

        private void make() {
            cam = new EndCrystal(EntityType.END_CRYSTAL, mc.level);
            mc.setCameraEntity(cam);
        }

        void place() {
            cam.setPos(x, y - cam.getEyeHeight(), z);
            cam.setYRot(yaw);
            cam.setXRot(pitch);
            cam.setOldPosAndRot();
        }

        void frame(float partial) {
            LocalPlayer p = mc.player;
            if (p == null || mc.level == null) {
                return;
            }
            if (cam == null || cam.level() != mc.level) {
                make();
            } else if (mc.getCameraEntity() != cam) {
                mc.setCameraEntity(cam);
            }
            float dy = p.getYRot() - savedYaw;
            float dp = p.getXRot() - savedPitch;
            yaw += dy;
            pitch = Mth.clamp(pitch + dp, -90f, 90f);
            p.setYRot(savedYaw);
            p.setXRot(savedPitch);
            long now = System.nanoTime();
            double dt = Math.min(0.1, (now - last) / 1.0e9);
            last = now;
            move(dt, partial);
            place();
        }

        @Override
        public void onTick() {
            frame(1f);
        }

        @Override
        public void onRender(GuiGraphics g, float partial) {
            frame(partial);
        }

        @Override
        public void onDisable() {
            if (mc.player != null && mc.getCameraEntity() == cam) {
                mc.setCameraEntity(mc.player);
            }
            cam = null;
        }
    }

    private static boolean key(int k) {
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS;
    }

    /** Freie Kamera durch Waende; der Spieler steht still. W/A/S/D, Leertaste hoch, Shift runter. */
    static final class Freecam extends CamBase {
        private final Setting speed = num("Tempo", 12, 2, 60, 1);

        Freecam() {
            super("Freecam", "Freelook", "Freie Kamera durch Waende (WASD, Leertaste hoch, Shift runter); dein Spieler steht still");
        }

        @Override
        void move(double dt, float partial) {
            if (mc.screen != null) {
                return;
            }
            double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
            double fx = -Math.sin(yr) * Math.cos(pr), fy = -Math.sin(pr), fz = Math.cos(yr) * Math.cos(pr);
            double rx = -Math.cos(yr), rz = -Math.sin(yr);
            double f = (key(GLFW.GLFW_KEY_W) ? 1 : 0) - (key(GLFW.GLFW_KEY_S) ? 1 : 0);
            double r = (key(GLFW.GLFW_KEY_D) ? 1 : 0) - (key(GLFW.GLFW_KEY_A) ? 1 : 0);
            double u = (key(GLFW.GLFW_KEY_SPACE) ? 1 : 0) - (key(GLFW.GLFW_KEY_LEFT_SHIFT) ? 1 : 0);
            double vx = fx * f + rx * r, vy = fy * f + u, vz = fz * f + rz * r;
            double len = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (len > 0) {
                double s = speed.get() * dt / len;
                x += vx * s;
                y += vy * s;
                z += vz * s;
            }
        }

        /** Vor jedem Tick: Bewegungstasten fuer den echten Spieler loeschen. */
        @Override
        public void onPreTick() {
            var o = mc.options;
            o.keyUp.setDown(false);
            o.keyDown.setDown(false);
            o.keyLeft.setDown(false);
            o.keyRight.setDown(false);
            o.keyJump.setDown(false);
            o.keyShift.setDown(false);
            o.keySprint.setDown(false);
        }
    }

    /** Umschauen, ohne dass sich dein Spieler dreht. Die Kamera bleibt an deinem Kopf. */
    static final class Freelook extends CamBase {
        Freelook() {
            super("Freelook", "Freecam", "Dreht nur die Kamera, dein Spieler schaut und laeuft weiter geradeaus");
        }

        @Override
        void move(double dt, float partial) {
            Vec3 e = mc.player.getEyePosition(partial);
            x = e.x;
            y = e.y;
            z = e.z;
        }
    }

    private CameraModules() {
    }
}
