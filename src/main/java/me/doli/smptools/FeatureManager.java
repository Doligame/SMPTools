package me.doli.smptools;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Reads/writes feature values from config.yml and keeps a parsed cache. */
public final class FeatureManager {

    private final SMPTools plugin;
    private final Map<Feature, Boolean> toggles = new EnumMap<>(Feature.class);
    private final Map<Feature, Integer> numbers = new EnumMap<>(Feature.class);
    private final Map<Feature, Set<Material>> materialLists = new EnumMap<>(Feature.class);
    private final Set<NamespacedKey> blockedEnchants = new LinkedHashSet<>();
    private final Map<Material, Integer> itemLimits = new LinkedHashMap<>();
    /** enchantment -> highest allowed level (only for enchants that are capped below vanilla max). */
    private final Map<NamespacedKey, Integer> enchantLimits = new LinkedHashMap<>();
    /** effect -> lowest blocked level (1 = every level, 2 = level II and up, ...). */
    private final Map<NamespacedKey, Integer> blockedPotions = new LinkedHashMap<>();

    private static final String ENCHANT_LIMITS_PATH = "features.enchant-limits";

    public FeatureManager(SMPTools plugin) {
        this.plugin = plugin;
        load();
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public void load() {
        toggles.clear();
        numbers.clear();
        materialLists.clear();
        blockedEnchants.clear();
        itemLimits.clear();
        enchantLimits.clear();
        blockedPotions.clear();
        FileConfiguration c = cfg();
        readKeyMap(c, ENCHANT_LIMITS_PATH, enchantLimits);
        for (Feature f : Feature.values()) {
            switch (f.type()) {
                case TOGGLE -> toggles.put(f, c.getBoolean(f.path(), f.defaultToggle()));
                case NUMBER -> numbers.put(f, Math.max(f.min(), c.getInt(f.path(), f.defaultNumber())));
                case MATERIAL_LIST -> {
                    Set<Material> set = new LinkedHashSet<>();
                    for (String s : c.getStringList(f.path())) {
                        Material m = Material.matchMaterial(s);
                        if (m != null) set.add(m);
                        else plugin.getLogger().warning("Unknown material in " + f.path() + ": " + s);
                    }
                    materialLists.put(f, set);
                }
                case ENCHANT_LIST -> {
                    for (String s : c.getStringList(f.path())) {
                        NamespacedKey key = NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
                        if (key != null) blockedEnchants.add(key);
                    }
                }
                case POTION_MAP -> readKeyMap(c, f.path(), blockedPotions);
                case BORDER -> {
                }
                case LIMIT_MAP -> {
                    ConfigurationSection sec = c.getConfigurationSection(f.path());
                    if (sec != null) {
                        for (String k : sec.getKeys(false)) {
                            Material m = Material.matchMaterial(k);
                            if (m != null) itemLimits.put(m, Math.max(0, sec.getInt(k)));
                        }
                    }
                }
            }
        }
    }

    private void readKeyMap(FileConfiguration c, String path, Map<NamespacedKey, Integer> into) {
        ConfigurationSection sec = c.getConfigurationSection(path);
        if (sec == null) return;
        for (String k : sec.getKeys(false)) {
            NamespacedKey key = NamespacedKey.fromString(k.toLowerCase(Locale.ROOT));
            if (key != null && sec.getInt(k) > 0) into.put(key, sec.getInt(k));
        }
    }

    private void writeKeyMap(String path, Map<NamespacedKey, Integer> map) {
        cfg().set(path, null);
        // NamespacedKeys contain ':' which YAML paths treat fine, but '.' would split them; keys never contain '.'.
        for (Map.Entry<NamespacedKey, Integer> e : map.entrySet()) cfg().set(path + "." + e.getKey(), e.getValue());
    }

    // ---- getters ----

    public boolean on(Feature f) {
        if (!f.isAvailable() && f == Feature.ATTRIBUTE_SWAP) return false;
        return toggles.getOrDefault(f, f.defaultToggle());
    }

    public int number(Feature f) {
        return numbers.getOrDefault(f, f.defaultNumber());
    }

    public Set<Material> materials(Feature f) {
        return materialLists.getOrDefault(f, Set.of());
    }

    public Set<NamespacedKey> blockedEnchants() {
        return blockedEnchants;
    }

    public Map<Material, Integer> itemLimits() {
        return itemLimits;
    }

    public Map<NamespacedKey, Integer> enchantLimits() {
        return enchantLimits;
    }

    public Map<NamespacedKey, Integer> blockedPotions() {
        return blockedPotions;
    }

    // ---- setters (save + apply) ----

    public void setToggle(Feature f, boolean value) {
        toggles.put(f, value);
        cfg().set(f.path(), value);
        changed(f);
    }

    public void setNumber(Feature f, int value) {
        value = Math.max(f.min(), value);
        numbers.put(f, value);
        cfg().set(f.path(), value);
        changed(f);
    }

    public void toggleMaterial(Feature f, Material m) {
        Set<Material> set = new LinkedHashSet<>(materials(f));
        if (!set.remove(m)) set.add(m);
        materialLists.put(f, set);
        List<String> out = new ArrayList<>();
        for (Material mat : set) out.add(mat.name());
        cfg().set(f.path(), out);
        changed(f);
    }

    /**
     * Highest allowed level for an enchantment: 0 blocks it, maxLevel or more removes every rule.
     */
    public void setEnchantRule(NamespacedKey key, int level, int maxLevel) {
        blockedEnchants.remove(key);
        enchantLimits.remove(key);
        if (level <= 0) blockedEnchants.add(key);
        else if (level < maxLevel) enchantLimits.put(key, level);
        List<String> out = new ArrayList<>();
        for (NamespacedKey k : blockedEnchants) out.add(k.toString());
        cfg().set(Feature.ENCHANT_BLOCKER.path(), out);
        writeKeyMap(ENCHANT_LIMITS_PATH, enchantLimits);
        changed(Feature.ENCHANT_BLOCKER);
    }

    /** minLevel 0 allows the effect again, 1 blocks every level, 2 blocks level II and up. */
    public void setPotionBlock(NamespacedKey key, int minLevel) {
        if (minLevel <= 0) blockedPotions.remove(key);
        else blockedPotions.put(key, minLevel);
        writeKeyMap(Feature.POTION_BLOCKER.path(), blockedPotions);
        changed(Feature.POTION_BLOCKER);
    }

    /** limit &lt; 0 removes the entry. */
    public void setLimit(Material m, int limit) {
        if (limit < 0) itemLimits.remove(m);
        else itemLimits.put(m, limit);
        cfg().set(Feature.ITEM_LIMIT.path(), null);
        for (Map.Entry<Material, Integer> e : itemLimits.entrySet()) {
            cfg().set(Feature.ITEM_LIMIT.path() + "." + e.getKey().name(), e.getValue());
        }
        changed(Feature.ITEM_LIMIT);
    }

    private void changed(Feature f) {
        plugin.saveConfig();
        plugin.applyFeature(f);
        plugin.refreshMenus();
    }
}
