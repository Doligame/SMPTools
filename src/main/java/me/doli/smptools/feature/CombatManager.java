package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** PvP toggle, new-player protection, combat tag, combat log, elytra/riptide in combat. */
public final class CombatManager implements Listener {

    private final SMPTools plugin;
    private final Map<UUID, Long> tagUntil = new HashMap<>();
    private final Map<UUID, Long> protection = new HashMap<>();
    /** Who each tagged player is fighting, so combat can end when the opponent dies. */
    private final Map<UUID, Set<UUID>> opponents = new HashMap<>();

    public CombatManager(SMPTools plugin) {
        this.plugin = plugin;
    }

    public void start() {
        for (Player p : Bukkit.getOnlinePlayers()) loadProtection(p);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickTags, 10L, 10L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickProtection, 20L, 20L);
    }

    // ---------------- helpers ----------------

    public static Player attacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) return p;
        return null;
    }

    public boolean inCombat(Player p) {
        Long until = tagUntil.get(p.getUniqueId());
        return until != null && until > System.currentTimeMillis();
    }

    private long tagMillis() {
        return Text.parseDuration(plugin.getConfig().getString("combat-log.timer", "1m"), 60) * 1000L;
    }

    private void tag(Player p, Player opponent) {
        boolean was = inCombat(p);
        tagUntil.put(p.getUniqueId(), System.currentTimeMillis() + tagMillis());
        opponents.computeIfAbsent(p.getUniqueId(), id -> new HashSet<>()).add(opponent.getUniqueId());
        if (!was && plugin.features().on(Feature.COMBAT_LOG)) {
            plugin.msg(p, "<red>You are in combat! Don't log out.");
        }
        if (p.isGliding() && !plugin.features().on(Feature.ELYTRA_IN_COMBAT)) {
            p.setGliding(false);
        }
    }

    // ---------------- protection ----------------

    private boolean protectionOn() {
        return plugin.features().on(Feature.PVP_PROTECTION_ON);
    }

    public long protectionLeft(Player p) {
        return protection.getOrDefault(p.getUniqueId(), 0L);
    }

    public boolean isProtected(Player p) {
        return protectionOn() && protectionLeft(p) > 0;
    }

    public void setProtection(Player p, long seconds) {
        if (seconds <= 0) protection.remove(p.getUniqueId());
        else protection.put(p.getUniqueId(), seconds);
        plugin.data().setProtection(p.getUniqueId(), seconds);
    }

    private void loadProtection(Player p) {
        long left = plugin.data().protection(p.getUniqueId());
        if (left > 0) protection.put(p.getUniqueId(), left);
    }

    private void tickProtection() {
        if (!protectionOn()) return;
        Iterator<Map.Entry<UUID, Long>> it = protection.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) continue;
            long left = e.getValue() - 1;
            if (left <= 0) {
                it.remove();
                plugin.data().setProtection(e.getKey(), 0);
                plugin.msg(p, "<yellow>Your PvP protection has ended.");
            } else {
                e.setValue(left);
            }
        }
    }

    public void saveAll() {
        protection.forEach((id, left) -> plugin.data().setProtection(id, left));
    }

    // ---------------- events ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = attacker(e.getDamager());
        if (attacker == null || attacker.equals(victim)) return;
        if (!plugin.features().on(Feature.PVP)) {
            e.setCancelled(true);
            attacker.sendActionBar(Text.c("<red>PvP is disabled."));
            return;
        }
        if (isProtected(victim)) {
            e.setCancelled(true);
            attacker.sendActionBar(Text.c("<red>That player has new-player PvP protection."));
            return;
        }
        if (isProtected(attacker)) {
            if (plugin.getConfig().getBoolean("pvp-protection.end-on-attack", false)) {
                setProtection(attacker, 0);
                plugin.msg(attacker, "<yellow>You attacked a player, so your PvP protection has ended.");
                return;
            }
            e.setCancelled(true);
            attacker.sendActionBar(Text.c("<red>You have PvP protection. Use /smptools protection off to remove it."));
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        long seconds = Text.parseDuration(plugin.getConfig().getString("pvp-protection.after-respawn", "0s"), 0);
        Player p = e.getPlayer();
        if (seconds <= 0 || !protectionOn() || protectionLeft(p) >= seconds) return;
        setProtection(p, seconds);
        plugin.msg(p, "<green>You have <yellow>" + Text.formatTime(seconds) + "<green> of PvP protection after respawning.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandInCombat(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!inCombat(p) || p.hasPermission(SMPTools.PERM_BYPASS)) return;
        String cmd = e.getMessage().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        cmd = cmd.substring(cmd.indexOf(':') + 1); // "essentials:home" -> "home"
        for (String blocked : plugin.getConfig().getStringList("combat-log.blocked-commands")) {
            if (blocked.toLowerCase(Locale.ROOT).replace("/", "").equals(cmd)) {
                e.setCancelled(true);
                plugin.msg(p, "<red>You can't use /" + cmd + " while in combat.");
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTag(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = attacker(e.getDamager());
        if (attacker == null || attacker.equals(victim)) return;
        tag(victim, attacker);
        tag(attacker, victim);
    }

    private void tickTags() {
        long now = System.currentTimeMillis();
        boolean show = plugin.features().on(Feature.COMBAT_LOG);
        Iterator<Map.Entry<UUID, Long>> it = tagUntil.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) {
                it.remove();
                opponents.remove(e.getKey());
                continue;
            }
            long left = e.getValue() - now;
            if (left <= 0) {
                it.remove();
                opponents.remove(e.getKey());
                if (show) p.sendActionBar(Text.c("<green>You are no longer in combat."));
            } else if (show) {
                p.sendActionBar(Text.c("<red>In combat: <white>" + Text.formatTime((left + 999) / 1000)));
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        loadProtection(p);
        int minutes = plugin.features().number(Feature.PVP_PROTECTION);
        if (!p.hasPlayedBefore() && protectionOn()) {
            setProtection(p, minutes * 60L);
            plugin.msg(p, "<green>You have <yellow>" + minutes + " minutes<green> of PvP protection. Use <yellow>/smptools protection off<green> to end it early.");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        Long left = protection.remove(p.getUniqueId());
        plugin.data().setProtection(p.getUniqueId(), left == null ? 0 : left);
        if (!inCombat(p)) {
            tagUntil.remove(p.getUniqueId());
            opponents.remove(p.getUniqueId());
            return;
        }
        tagUntil.remove(p.getUniqueId());
        if (!plugin.features().on(Feature.COMBAT_LOG) || p.hasPermission(SMPTools.PERM_BYPASS)) return;
        if (e.getReason() == PlayerQuitEvent.QuitReason.KICKED) return;
        p.setHealth(0.0);
        if (plugin.getConfig().getBoolean("combat-log.broadcast", true)) {
            plugin.broadcast("<red>" + p.getName() + " logged out during combat and died.");
        }
    }

    /** When a player dies, their combat ends, and so does the combat of everyone who was only fighting them. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        UUID dead = e.getEntity().getUniqueId();
        tagUntil.remove(dead);
        Set<UUID> opps = opponents.remove(dead);
        if (opps == null) return;
        for (UUID id : opps) {
            Set<UUID> theirs = opponents.get(id);
            if (theirs == null) continue;
            theirs.remove(dead);
            if (!theirs.isEmpty()) continue;
            opponents.remove(id);
            if (tagUntil.remove(id) == null) continue;
            Player p = Bukkit.getPlayer(id);
            if (p != null && plugin.features().on(Feature.COMBAT_LOG)) {
                p.sendActionBar(Text.c("<green>You are no longer in combat."));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent e) {
        if (!e.isGliding() || !(e.getEntity() instanceof Player p)) return;
        if (!plugin.features().on(Feature.ELYTRA) && !p.hasPermission(SMPTools.PERM_BYPASS)) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>Elytra are disabled on this server."));
            return;
        }
        if (inCombat(p) && !plugin.features().on(Feature.ELYTRA_IN_COMBAT)) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>You can't use an elytra in combat."));
        }
    }

    @EventHandler
    public void onRiptide(PlayerInteractEvent e) {
        if (!e.getAction().isRightClick()) return;
        ItemStack item = e.getItem();
        if (item == null || item.getType() != Material.TRIDENT) return;
        if (item.getEnchantmentLevel(Enchantment.RIPTIDE) <= 0) return;
        Player p = e.getPlayer();
        if (inCombat(p) && !plugin.features().on(Feature.TRIDENT_IN_COMBAT)) {
            e.setUseItemInHand(Event.Result.DENY);
            p.sendActionBar(Text.c("<red>You can't use riptide in combat."));
        }
    }
}
