package de.pbil.client;

public enum Category {
    COMBAT("Combat", 0xFFFF5C6C),
    MISC("Misc", 0xFFB57BFF),
    DONUT("Donut", 0xFFFF9F43),
    BASE("Base Finding", 0xFF2EE6C5),
    CLIENT("Pbil Client", 0xFFFFC53D),
    MOVEMENT("Movement", 0xFF5CE673),
    MACRO("Macro", 0xFFFF6FB5),
    RENDER("Render", 0xFF4DB8FF),
    VISUALS("Visuals", 0xFFD36BFF);

    public final String label;
    public final int color;

    Category(String label, int color) {
        this.label = label;
        this.color = color;
    }
}
