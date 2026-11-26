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
        FileConfiguration c = cfg();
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

    public void toggleEnchant(NamespacedKey key) {
        if (!blockedEnchants.remove(key)) blockedEnchants.add(key);
        List<String> out = new ArrayList<>();
        for (NamespacedKey k : blockedEnchants) out.add(k.toString());
        cfg().set(Feature.ENCHANT_BLOCKER.path(), out);
        changed(Feature.ENCHANT_BLOCKER);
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
