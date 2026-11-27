package de.pbil.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Einfacher Zeilen-Stapel links im Bild, damit sich HUD-Module nicht ueberdecken. */
final class Hud {
    static int y = 140;

    static void reset() {
        y = 140;
    }

    static void line(GuiGraphics g, String text, int color) {
        g.drawString(Minecraft.getInstance().font, text, 4, y, color, true);
        y += 10;
    }

    /** Reserviert einen Block der Hoehe h und gibt dessen obere Kante zurueck. */
    static int block(int h) {
        int r = y;
        y += h + 3;
        return r;
    }

    private Hud() {
    }
}
