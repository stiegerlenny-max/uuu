package de.pbil.client;

import org.lwjgl.glfw.GLFW;

/** Tastenabfrage direkt ueber GLFW (fuer Modul-Tasten) und lesbare Namen. */
final class Keys {
    static boolean down(int key) {
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && key >= 0 && GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
    }

    /** Erste gerade gedrueckte Taste (ESC wird ignoriert) oder -1. */
    static int firstPressed() {
        for (int k = 32; k <= GLFW.GLFW_KEY_LAST; k++) {
            if (k != GLFW.GLFW_KEY_ESCAPE && down(k)) {
                return k;
            }
        }
        return -1;
    }

    static String name(int k) {
        if (k < 0) {
            return "Keine";
        }
        switch (k) {
            case GLFW.GLFW_KEY_SPACE: return "Space";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "L-Shift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "R-Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "L-Strg";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "R-Strg";
            case GLFW.GLFW_KEY_LEFT_ALT: return "L-Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "R-Alt";
            case GLFW.GLFW_KEY_TAB: return "Tab";
            case GLFW.GLFW_KEY_ENTER: return "Enter";
            case GLFW.GLFW_KEY_BACKSPACE: return "Backspace";
            case GLFW.GLFW_KEY_INSERT: return "Einfg";
            case GLFW.GLFW_KEY_DELETE: return "Entf";
            case GLFW.GLFW_KEY_HOME: return "Pos1";
            case GLFW.GLFW_KEY_END: return "Ende";
            case GLFW.GLFW_KEY_PAGE_UP: return "BildHoch";
            case GLFW.GLFW_KEY_PAGE_DOWN: return "BildRunter";
            case GLFW.GLFW_KEY_RIGHT: return "Pfeil R";
            case GLFW.GLFW_KEY_LEFT: return "Pfeil L";
            case GLFW.GLFW_KEY_DOWN: return "Pfeil Runter";
            case GLFW.GLFW_KEY_UP: return "Pfeil Hoch";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "Caps";
            default:
                break;
        }
        if (k >= GLFW.GLFW_KEY_F1 && k <= GLFW.GLFW_KEY_F25) {
            return "F" + (k - GLFW.GLFW_KEY_F1 + 1);
        }
        if (k >= GLFW.GLFW_KEY_KP_0 && k <= GLFW.GLFW_KEY_KP_9) {
            return "Num " + (k - GLFW.GLFW_KEY_KP_0);
        }
        String n = GLFW.glfwGetKeyName(k, 0);
        return n != null ? n.toUpperCase(java.util.Locale.ROOT) : "Taste " + k;
    }

    private Keys() {
    }
}
