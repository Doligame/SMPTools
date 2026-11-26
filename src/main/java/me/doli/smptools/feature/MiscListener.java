package me.doli.smptools.feature;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** XP clumps, anti stasis chamber and tree miner. */
public final class MiscListener implements Listener {

    private final SMPTools plugin;
    private boolean felling;

    public MiscListener(SMPTools plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::checkPearls, 20L, 20L);
    }

    // ---------------- XP clumps ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onXp(PlayerPickupExperienceEvent e) {
        if (!plugin.features().on(Feature.CLUMPS)) return;
        ExperienceOrb orb = e.getExperienceOrb();
        int total = orb.getExperience();
        for (Entity near : orb.getNearbyEntities(2, 2, 2)) {
            if (near instanceof ExperienceOrb other && other.isValid()) {
                total += other.getExperience();
                other.remove();
            }
        }
        orb.setExperience(total);
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> p.setExpCooldown(0));
    }

    // ---------------- anti stasis ----------------

    private void checkPearls() {
        if (!plugin.features().on(Feature.ANTI_STASIS)) return;
        long maxTicks = 20L * Text.parseDuration(plugin.getConfig().getString("anti-stasis.max-pearl-age", "30s"), 30);
        for (World w : Bukkit.getWorlds()) {
            for (EnderPearl pearl : w.getEntitiesByClass(EnderPearl.class)) {
                Material at = pearl.getLocation().getBlock().getType();
                boolean stasis = at == Material.BUBBLE_COLUMN
                        && pearl.getVelocity().lengthSquared() < 0.05 && pearl.getTicksLived() > 40;
                if (stasis || pearl.getTicksLived() > maxTicks) {
                    if (pearl.getShooter() instanceof Player p && p.isOnline()) {
                        plugin.msg(p, "<red>Your ender pearl was removed (stasis chambers are disabled).");
                    }
                    pearl.remove();
                }
            }
        }
    }

    // ---------------- tree miner ----------------

    private static boolean isLog(Material m) {
        return Tag.LOGS.isTagged(m);
    }

    private static boolean isNaturalLeaves(Block b) {
        Material m = b.getType();
        if (m == Material.NETHER_WART_BLOCK || m == Material.WARPED_WART_BLOCK || m == Material.SHROOMLIGHT) return true;
        return b.getBlockData() instanceof Leaves leaves && !leaves.isPersistent();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (felling || !plugin.features().on(Feature.TREE_MINER)) return;
        Player p = e.getPlayer();
        if (p.isSneaking()) return;
        ItemStack tool = p.getInventory().getItemInMainHand();
        if (!tool.getType().name().endsWith("_AXE")) return;
        Block origin = e.getBlock();
        if (!isLog(origin.getType())) return;

        int max = Math.max(1, plugin.getConfig().getInt("tree-miner.max-logs", 128));
        List<Block> logs = new ArrayList<>();
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);
        boolean natural = false;
        while (!queue.isEmpty() && logs.size() < max) {
            Block b = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block n = b.getRelative(dx, dy, dz);
                        if (!natural && isNaturalLeaves(n)) natural = true;
                        if (seen.add(n) && isLog(n.getType())) {
                            logs.add(n);
                            queue.add(n);
                        }
                    }
                }
            }
        }
        if (logs.isEmpty() || (!natural && plugin.getConfig().getBoolean("tree-miner.require-leaves", true))) return;

        felling = true;
        try {
            for (Block log : logs) {
                if (p.getInventory().getItemInMainHand().getType().isAir()) break;
                // Let claim/logging plugins see (and cancel) every extra log.
                if (!new BlockBreakEvent(log, p).callEvent()) continue;
                log.breakNaturally(p.getInventory().getItemInMainHand());
                p.damageItemStack(EquipmentSlot.HAND, 1);
            }
        } finally {
            felling = false;
        }
    }
}
