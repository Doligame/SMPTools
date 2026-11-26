package me.doli.smptools;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Persistent plugin data (data.yml): warnings, mace count, PvP protection, hardcore deaths. */
public final class DataStore {

    private final SMPTools plugin;
    private final File file;
    private YamlConfiguration yml;
    private boolean dirty;

    public DataStore(SMPTools plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        if (!dirty) return;
        try {
            yml.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    private void set(String path, Object value) {
        yml.set(path, value);
        dirty = true;
    }

    // ---- warnings ----

    public List<String> warns(UUID id) {
        return new ArrayList<>(yml.getStringList("warns." + id));
    }

    public int addWarn(UUID id, String entry) {
        List<String> list = warns(id);
        list.add(entry);
        set("warns." + id, list);
        save();
        return list.size();
    }

    public void clearWarns(UUID id) {
        set("warns." + id, null);
        save();
    }

    // ---- mace ----

    public int macesCrafted() {
        return yml.getInt("maces-crafted", 0);
    }

    public void addMaceCrafted() {
        set("maces-crafted", macesCrafted() + 1);
        save();
    }

    public void resetMaces() {
        set("maces-crafted", 0);
        save();
    }

    // ---- PvP protection (seconds left) ----

    public long protection(UUID id) {
        return yml.getLong("protection." + id, 0);
    }

    public void setProtection(UUID id, long seconds) {
        set("protection." + id, seconds > 0 ? seconds : null);
    }

    // ---- hardcore ----

    public boolean isDead(UUID id) {
        return yml.getStringList("hardcore-dead").contains(id.toString());
    }

    public void setDead(UUID id, boolean dead) {
        List<String> list = new ArrayList<>(yml.getStringList("hardcore-dead"));
        list.remove(id.toString());
        if (dead) list.add(id.toString());
        set("hardcore-dead", list);
        save();
    }

    public boolean consumeRevive(UUID id) {
        List<String> list = new ArrayList<>(yml.getStringList("hardcore-revived"));
        boolean had = list.remove(id.toString());
        if (had) {
            set("hardcore-revived", list);
            save();
        }
        return had;
    }

    public void addRevive(UUID id) {
        List<String> list = new ArrayList<>(yml.getStringList("hardcore-revived"));
        if (!list.contains(id.toString())) list.add(id.toString());
        set("hardcore-revived", list);
        save();
    }
}
