package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import java.util.List;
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
        Player killer = victim.getKiller();
        if (plugin.features().on(Feature.HEAD_DROP) && killer != null && !killer.equals(victim)) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(victim);
            meta.lore(List.of(Text.c("<gray>Killed by <white>" + killer.getName())));
            head.setItemMeta(meta);
            // Dropped separately so it still drops with keep inventory on.
            victim.getWorld().dropItemNaturally(victim.getLocation(), head);
        }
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        if (plugin.features().on(Feature.CHAT) || p.hasPermission(SMPTools.PERM_ADMIN)) return;
        e.setCancelled(true);
        plugin.msg(p, "<red>Chat is muted right now.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPhantom(CreatureSpawnEvent e) {
        if (e.getEntityType() == EntityType.PHANTOM && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
                && !plugin.features().on(Feature.PHANTOMS)) {
            e.setCancelled(true);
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
