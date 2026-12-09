package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.FeatureManager;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Compat;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Tripwire;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.WitherSkull;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.entity.EntityBreakDoorEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;

/** TNT/mob griefing, dimensions, crystals, anchors, beds. */
public final class WorldRulesListener implements Listener {

    private final SMPTools plugin;

    public WorldRulesListener(SMPTools plugin) {
        this.plugin = plugin;
    }

    private FeatureManager f() {
        return plugin.features();
    }

    // ---------------- explosions / griefing ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        Entity ent = e.getEntity();
        boolean tnt = ent instanceof TNTPrimed || ent instanceof ExplosiveMinecart;
        if (tnt) {
            if (!f().on(Feature.TNT_GRIEF)) e.blockList().clear();
            return;
        }
        boolean mob = ent instanceof Enemy || ent instanceof Fireball || ent instanceof WitherSkull;
        if (mob && !f().on(Feature.MOB_GRIEF)) e.blockList().clear();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobChangeBlock(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof Enemy && !f().on(Feature.MOB_GRIEF)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakDoor(EntityBreakDoorEvent e) {
        if (!f().on(Feature.MOB_GRIEF)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTntDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (!(e.getDamager() instanceof TNTPrimed) && !(e.getDamager() instanceof ExplosiveMinecart)) return;
        if (f().on(Feature.TNT_INSTA_KILL)) return;
        double cap = plugin.getConfig().getDouble("tnt-damage-cap", 10.0);
        if (e.getDamage() > cap) e.setDamage(cap);
    }

    // ---------------- dimensions ----------------

    private boolean blockedDimension(World target) {
        if (target == null) return false;
        return switch (target.getEnvironment()) {
            case NETHER -> !f().on(Feature.NETHER);
            case THE_END -> !f().on(Feature.END);
            default -> false;
        };
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (e.getTo() == null || !blockedDimension(e.getTo().getWorld())) return;
        if (e.getPlayer().hasPermission(SMPTools.PERM_BYPASS)) return;
        e.setCancelled(true);
        e.getPlayer().sendActionBar(Text.c("<red>" + (e.getTo().getWorld().getEnvironment() == World.Environment.NETHER ? "The Nether" : "The End") + " is disabled."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent e) {
        if (e.getTo() != null && blockedDimension(e.getTo().getWorld())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortalCreate(PortalCreateEvent e) {
        if (e.getReason() == PortalCreateEvent.CreateReason.FIRE && !f().on(Feature.NETHER)) {
            e.setCancelled(true);
            if (e.getEntity() instanceof Player p) p.sendActionBar(Text.c("<red>The Nether is disabled."));
        }
    }

    // ---------------- string duper (1.21.2+) ----------------

    /** Mojang patched string dupers in 1.21.2, so on those versions we rebuild the duper ourselves. */
    private static final boolean OWN_STRING_DUPER = !Compat.versionBefore(1, 21, 2);

    /**
     * Water flowing out of a waterlogged trapdoor into tripwire string that is attached to a hook:
     * keep the string in place and drop one string, every time the water tries to wash it away.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStringDupe(BlockFromToEvent e) {
        if (!OWN_STRING_DUPER || !f().on(Feature.STRING_DUPER)) return;
        Block wire = e.getToBlock();
        if (wire.getType() != Material.TRIPWIRE || !(wire.getBlockData() instanceof Tripwire data) || !data.isAttached()) return;
        Block source = e.getBlock();
        if (!Tag.TRAPDOORS.isTagged(source.getType())
                || !(source.getBlockData() instanceof Waterlogged water) || !water.isWaterlogged()) return;
        e.setCancelled(true);
        wire.getWorld().dropItem(wire.getLocation().add(0.5, 0.1, 0.5), new ItemStack(Material.STRING, 1));
        // A powered string stops the water from triggering it again, so reset it right away.
        if (data.isPowered()) {
            data.setPowered(false);
            wire.setBlockData(data, true);
        }
    }

    // ---------------- crystals / anchors / beds ----------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        Player p = e.getPlayer();
        if (p.hasPermission(SMPTools.PERM_BYPASS)) return;
        Block block = e.getClickedBlock();
        World.Environment env = block.getWorld().getEnvironment();
        ItemStack item = e.getItem();

        if (item != null && item.getType() == Material.END_CRYSTAL && !f().on(Feature.END_CRYSTALS)
                && env != World.Environment.THE_END
                && (block.getType() == Material.OBSIDIAN || block.getType() == Material.BEDROCK)) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>End crystals are disabled."));
            return;
        }
        if (block.getType() == Material.RESPAWN_ANCHOR && env != World.Environment.NETHER && !f().on(Feature.ANCHORS)) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>Anchor explosions are disabled."));
            return;
        }
        if (Tag.BEDS.isTagged(block.getType()) && env != World.Environment.NORMAL && !f().on(Feature.BED_BOMBING)) {
            e.setCancelled(true);
            p.sendActionBar(Text.c("<red>Bed explosions are disabled."));
        }
    }
}
