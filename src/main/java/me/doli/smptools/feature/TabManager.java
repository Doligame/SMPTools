package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Tab list header/footer from config.yml (tab.header / tab.footer). */
public final class TabManager {

    private final SMPTools plugin;
    private boolean wasOn;

    public TabManager(SMPTools plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(1, plugin.getConfig().getLong("tab.update-ticks", 20));
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, interval, interval);
    }

    public void refresh() {
        update();
    }

    private void update() {
        boolean on = plugin.features().on(Feature.TAB);
        if (!on) {
            if (wasOn) {
                for (Player p : Bukkit.getOnlinePlayers()) p.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            }
            wasOn = false;
            return;
        }
        wasOn = true;
        String header = String.join("\n", plugin.getConfig().getStringList("tab.header"));
        String footer = String.join("\n", plugin.getConfig().getStringList("tab.footer"));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendPlayerListHeaderAndFooter(Text.c(Text.placeholders(header, p)), Text.c(Text.placeholders(footer, p)));
        }
    }
}
