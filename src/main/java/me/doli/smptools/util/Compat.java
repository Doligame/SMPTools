package me.doli.smptools.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/** Helpers for API that was renamed between 1.21 and 26.x. */
public final class Compat {

    private static final Attribute MAX_HEALTH = lookup("max_health", "generic.max_health");

    private Compat() {}

    private static Attribute lookup(String... keys) {
        for (String key : keys) {
            try {
                Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
                if (a != null) return a;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** True if the running Minecraft version is older than major.minor.patch (works for 1.21.x and 26.x). */
    public static boolean versionBefore(int major, int minor, int patch) {
        return versionBefore(org.bukkit.Bukkit.getMinecraftVersion(), major, minor, patch);
    }

    static boolean versionBefore(String version, int major, int minor, int patch) {
        int[] v = new int[3];
        String[] parts = version.split("[^0-9]+");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            try {
                v[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) {
            }
        }
        if (v[0] != major) return v[0] < major;
        if (v[1] != minor) return v[1] < minor;
        return v[2] < patch;
    }

    public static AttributeInstance maxHealthAttribute(Player p) {
        return MAX_HEALTH == null ? null : p.getAttribute(MAX_HEALTH);
    }

    public static double maxHealth(Player p) {
        AttributeInstance a = maxHealthAttribute(p);
        return a == null ? 20.0 : a.getValue();
    }
}
