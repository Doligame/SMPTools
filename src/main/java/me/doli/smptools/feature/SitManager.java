package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Sit on stairs, slabs and carpets. Seats are invisible, non-persistent display entities. */
public final class SitManager implements Listener {

    private final SMPTools plugin;
    /** seat entity id -> block it sits on */
    private final Map<UUID, Block> seats = new HashMap<>();

    public SitManager(SMPTools plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::cleanup, 40L, 40L);
    }

    /** @return seat height above the block's bottom, or -1 if you can't sit on it. */
    private double seatHeight(Block block) {
        BlockData data = block.getBlockData();
        if (data instanceof Stairs stairs) {
            return plugin.features().on(Feature.SIT_STAIRS) && stairs.getHalf() == Bisected.Half.BOTTOM ? 0.5 : -1;
        }
        if (data instanceof Slab slab) {
            return plugin.features().on(Feature.SIT_SLABS) && slab.getType() == Slab.Type.BOTTOM ? 0.5 : -1;
        }
        if (block.getType().name().endsWith("_CARPET")) {
            return plugin.features().on(Feature.SIT_CARPETS) ? 0.0625 : -1;
        }
        return -1;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Block block = e.getClickedBlock();
        if (block == null || p.isSneaking() || p.isInsideVehicle() || !p.getPassengers().isEmpty()) return;
        if (!p.getInventory().getItemInMainHand().getType().isAir()) return;
        double height = seatHeight(block);
        if (height < 0) return;
        if (seats.containsValue(block)) return;
        if (!block.getRelative(BlockFace.UP).isPassable()) return;
        if (p.getLocation().distanceSquared(block.getLocation().add(0.5, 0.5, 0.5)) > 9) return;

        Location loc = block.getLocation().add(0.5, height, 0.5);
        if (block.getBlockData() instanceof Stairs stairs) {
            loc.setDirection(stairs.getFacing().getOppositeFace().getDirection());
        } else {
            loc.setYaw(p.getLocation().getYaw());
        }
        Consumer<ItemDisplay> init = d -> {
            d.setPersistent(false);
            d.setInvulnerable(true);
            d.setGravity(false);
        };
        ItemDisplay seat = block.getWorld().spawn(loc, ItemDisplay.class, init);
        if (!seat.addPassenger(p)) {
            seat.remove();
            return;
        }
        seats.put(seat.getUniqueId(), block);
        e.setCancelled(true);
    }

    @EventHandler
    public void onDismount(EntityDismountEvent e) {
        Entity seat = e.getDismounted();
        if (!seats.containsKey(seat.getUniqueId())) return;
        seats.remove(seat.getUniqueId());
        Entity rider = e.getEntity();
        Location up = seat.getLocation().add(0, 0.5, 0);
        Bukkit.getScheduler().runTask(plugin, () -> {
            seat.remove();
            if (rider.isValid() && !rider.isInsideVehicle()) {
                up.setYaw(rider.getLocation().getYaw());
                up.setPitch(rider.getLocation().getPitch());
                rider.teleport(up);
            }
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Iterator<Map.Entry<UUID, Block>> it = seats.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Block> entry = it.next();
            if (!entry.getValue().equals(e.getBlock())) continue;
            Entity seat = Bukkit.getEntity(entry.getKey());
            it.remove();
            if (seat != null) {
                seat.eject();
                seat.remove();
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Entity vehicle = e.getPlayer().getVehicle();
        if (vehicle != null && seats.containsKey(vehicle.getUniqueId())) {
            seats.remove(vehicle.getUniqueId());
            vehicle.eject();
            vehicle.remove();
        }
    }

    private void cleanup() {
        Iterator<Map.Entry<UUID, Block>> it = seats.entrySet().iterator();
        while (it.hasNext()) {
            Entity seat = Bukkit.getEntity(it.next().getKey());
            if (seat == null || seat.getPassengers().isEmpty()) {
                it.remove();
                if (seat != null) seat.remove();
            }
        }
    }

    public void removeAll() {
        for (UUID id : seats.keySet()) {
            Entity seat = Bukkit.getEntity(id);
            if (seat != null) {
                seat.eject();
                seat.remove();
            }
        }
        seats.clear();
    }
}
