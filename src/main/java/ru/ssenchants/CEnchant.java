package ru.ssenchants;

import java.util.Locale;

public enum CEnchant {
    DRILL("drill"),
    LIGHTNER("lightner"),
    STEALER("stealer"),
    TELEPATHY("telepathy"),
    WOODCUTTER("woodcutter"),
    WISDOM("wisdom"),
    AUTOSMELT("autosmelt");

    public final String id;

    CEnchant(String id) {
        this.id = id;
    }

    public static CEnchant byId(String s) {
        if (s == null) return null;
        s = s.toLowerCase(Locale.ROOT);
        if (s.equals("telepation")) s = "telepathy"; // старое написание
        for (CEnchant e : values()) {
            if (e.id.equals(s)) return e;
        }
        return null;
    }
}
