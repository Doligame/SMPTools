package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Item cooldowns for ender pearls, enchanted golden apples, wind charges and the mace.
 * Pearls, apples and wind charges use Minecraft's own item cooldown, so players see the grey overlay.
 * Melee hits ignore item cooldowns, so the mace is tracked here.
 */
public final class CooldownListener implements Listener {

    private final SMPTools plugin;
    private final Map<UUID, Long> maceReadyAt = new HashMap<>();
    private final Map<UUID, Long> appleReadyAt = new HashMap<>();

    public CooldownListener(SMPTools plugin) {
        this.plugin = plugin;
    }

    private int seconds(Feature f) {
        return plugin.features().number(f);
    }

    /** Next tick, so it replaces the cooldown vanilla sets after the use. */
    private void cooldown(Player p, Material item, int seconds) {
        if (seconds <= 0 || p.hasPermission(SMPTools.PERM_BYPASS)) return;
        Bukkit.getScheduler().runTask(plugin, () -> p.setCooldown(item, seconds * 20));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onThrow(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player p)) return;
        if (e.getEntity() instanceof EnderPearl) cooldown(p, Material.ENDER_PEARL, seconds(Feature.PEARL_COOLDOWN));
        else if (e.getEntity() instanceof WindCharge) cooldown(p, Material.WIND_CHARGE, seconds(Feature.WIND_CHARGE_COOLDOWN));
    }

    /**
     * Set the apple cooldown right away (not next tick): holding right-click starts the next apple
     * the moment the first is eaten, and a cooldown that arrives a tick late lets it through.
     * The timestamp check also stops an apple whose eating already started.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent e) {
        if (e.getItem().getType() != Material.ENCHANTED_GOLDEN_APPLE) return;
        Player p = e.getPlayer();
        int seconds = seconds(Feature.GAPPLE_COOLDOWN);
        if (seconds <= 0 || p.hasPermission(SMPTools.PERM_BYPASS)) return;
        long now = System.currentTimeMillis();
        long ready = appleReadyAt.getOrDefault(p.getUniqueId(), 0L);
        if (now < ready) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>Enchanted apple cooldown: <white>" + Text.formatTime((ready - now + 999) / 1000)));
            return;
        }
        appleReadyAt.put(p.getUniqueId(), now + seconds * 1000L);
        p.setCooldown(Material.ENCHANTED_GOLDEN_APPLE, seconds * 20);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMaceHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || p.hasPermission(SMPTools.PERM_BYPASS)) return;
        if (p.getInventory().getItemInMainHand().getType() != Material.MACE) return;
        int seconds = seconds(Feature.MACE_COOLDOWN);
        if (seconds <= 0) return;
        long now = System.currentTimeMillis();
        long ready = maceReadyAt.getOrDefault(p.getUniqueId(), 0L);
        if (now < ready) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>Mace cooldown: <white>" + Text.formatTime((ready - now + 999) / 1000)));
            return;
        }
        maceReadyAt.put(p.getUniqueId(), now + seconds * 1000L);
        p.setCooldown(Material.MACE, seconds * 20);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        maceReadyAt.remove(e.getPlayer().getUniqueId());
        appleReadyAt.remove(e.getPlayer().getUniqueId());
    }
}
