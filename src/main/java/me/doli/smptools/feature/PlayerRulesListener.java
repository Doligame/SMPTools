package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/** Keep inventory, hardcore and one-player sleep. */
public final class PlayerRulesListener implements Listener {

    private final SMPTools plugin;

    public PlayerRulesListener(SMPTools plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        if (plugin.features().on(Feature.KEEP_INVENTORY)) {
            e.setKeepInventory(true);
            e.getDrops().clear();
            e.setKeepLevel(true);
            e.setDroppedExp(0);
        }

        if (plugin.features().on(Feature.HARDCORE) && !victim.hasPermission(SMPTools.PERM_BYPASS)) {
            plugin.data().setDead(victim.getUniqueId(), true);
            plugin.broadcast("<dark_red>" + victim.getName() + " has died and is out of the game.");
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (plugin.features().on(Feature.HARDCORE) && plugin.data().isDead(p.getUniqueId())) {
            Bukkit.getScheduler().runTask(plugin, () -> p.setGameMode(GameMode.SPECTATOR));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (plugin.data().consumeRevive(p.getUniqueId())) {
            if (p.getGameMode() == GameMode.SPECTATOR) p.setGameMode(GameMode.SURVIVAL);
            plugin.lifesteal().restoreHearts(p);
            plugin.msg(p, "<green>You have been revived!");
            return;
        }
        if (plugin.features().on(Feature.HARDCORE) && plugin.data().isDead(p.getUniqueId())) {
            p.setGameMode(GameMode.SPECTATOR);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSleep(PlayerBedEnterEvent e) {
        if (!plugin.features().on(Feature.ONE_PLAYER_SLEEP)) return;
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || !p.isSleeping()) return;
            World w = p.getWorld();
            long time = w.getFullTime();
            w.setFullTime(time - (time % 24000) + 24000);
            w.setStorm(false);
            w.setThundering(false);
            plugin.broadcast("<yellow>" + p.getName() + " slept through the night.");
        }, Math.max(1, 20L * Text.parseDuration(plugin.getConfig().getString("one-player-sleep.delay", "5s"), 5)));
    }
}
