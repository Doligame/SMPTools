package me.doli.smptools.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern DURATION = Pattern.compile("(\\d+)\\s*([smhd]?)", Pattern.CASE_INSENSITIVE);

    private Text() {}

    /** MiniMessage -> Component, non-italic unless the text says otherwise. */
    public static Component c(String miniMessage) {
        return MM.deserialize(miniMessage).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** DIAMOND_SWORD / minecraft:fire_aspect -> Diamond Sword / Fire Aspect */
    public static String pretty(String raw) {
        String s = raw.contains(":") ? raw.substring(raw.indexOf(':') + 1) : raw;
        StringBuilder out = new StringBuilder();
        for (String part : s.toLowerCase(Locale.ROOT).split("[_.]")) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    /** "1m" / "30s" / "1h30m" / "90" -> seconds */
    public static long parseDuration(String input, long fallback) {
        if (input == null) return fallback;
        Matcher m = DURATION.matcher(input.trim());
        long total = 0;
        boolean found = false;
        while (m.find()) {
            found = true;
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2).toLowerCase(Locale.ROOT)) {
                case "m" -> n * 60;
                case "h" -> n * 3600;
                case "d" -> n * 86400;
                default -> n;
            };
        }
        return found ? total : fallback;
    }

    public static String formatTime(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    public static String placeholders(String s, Player p) {
        double tps = Bukkit.getTPS()[0];
        return s.replace("{player}", p.getName())
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{ping}", String.valueOf(p.getPing()))
                .replace("{tps}", String.format(Locale.ROOT, "%.1f", Math.min(20.0, tps)))
                .replace("{world}", p.getWorld().getName())
                .replace("{kills}", String.valueOf(p.getStatistic(Statistic.PLAYER_KILLS)))
                .replace("{deaths}", String.valueOf(p.getStatistic(Statistic.DEATHS)))
                .replace("{hearts}", String.valueOf((int) Math.round(Compat.maxHealth(p) / 2.0)));
    }

    public static ItemStack item(Material material, String name, List<String> lore, boolean glow) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.displayName(c(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) lines.add(c(line));
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.values());
        if (glow) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }
}
