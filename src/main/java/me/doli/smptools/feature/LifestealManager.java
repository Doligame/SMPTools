package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Compat;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Date;
import java.util.List;

/**
 * Lifesteal: killing a player steals hearts. A player who reaches 0 hearts is permanently banned.
 * /withdrawheart [amount] turns your own hearts into Heart items; right-click a Heart to use it.
 */
public final class LifestealManager implements Listener, TabExecutor {

    private final SMPTools plugin;
    private final NamespacedKey heartKey;

    public LifestealManager(SMPTools plugin) {
        this.plugin = plugin;
        this.heartKey = new NamespacedKey(plugin, "heart");
    }

    private boolean enabled() {
        return plugin.features().on(Feature.LIFESTEAL);
    }

    /** Max hearts, in health points (1 heart = 2). */
    private double maxHealth() {
        return 2.0 * plugin.getConfig().getDouble("lifesteal.max-hearts", 20);
    }

    private double stepHealth() {
        return 2.0 * Math.max(1, plugin.getConfig().getInt("lifesteal.hearts-per-kill", 1));
    }

    // ---------------- heart item ----------------

    public ItemStack heartItem(int amount) {
        ItemStack item = Text.item(Material.NETHER_STAR, "<red>❤ Heart", List.of(
                "<gray>Right-click to gain <red>1 heart<gray>."), true);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(heartKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        item.setAmount(Math.max(1, amount));
        return item;
    }

    private boolean isHeart(ItemStack item) {
        return item != null && item.getType() == Material.NETHER_STAR && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(heartKey, PersistentDataType.BYTE);
    }

    private void give(Player p, ItemStack item) {
        for (ItemStack left : p.getInventory().addItem(item).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), left);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUseHeart(PlayerInteractEvent e) {
        if (!e.getAction().isRightClick() || !isHeart(e.getItem())) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        if (!enabled()) {
            p.sendActionBar(Text.c("<red>Lifesteal is disabled."));
            return;
        }
        AttributeInstance attr = Compat.maxHealthAttribute(p);
        if (attr == null) return;
        if (attr.getBaseValue() + 2 > maxHealth()) {
            p.sendActionBar(Text.c("<red>You already have the max amount of hearts."));
            return;
        }
        attr.setBaseValue(attr.getBaseValue() + 2);
        ItemStack hand = e.getHand() == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand() : p.getInventory().getItemInMainHand();
        hand.setAmount(hand.getAmount() - 1);
        p.sendActionBar(Text.c("<green>+1 heart <gray>(" + (int) (attr.getBaseValue() / 2) + " hearts)"));
    }

    /** A Heart is a Nether Star underneath, so keep it out of every recipe (e.g. beacons). */
    @EventHandler(priority = EventPriority.HIGH)
    public void onCraftWithHeart(PrepareItemCraftEvent e) {
        for (ItemStack it : e.getInventory().getMatrix()) {
            if (isHeart(it)) {
                e.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafterWithHeart(CrafterCraftEvent e) {
        if (!(e.getBlock().getState() instanceof Container crafter)) return;
        for (ItemStack it : crafter.getInventory().getContents()) {
            if (isHeart(it)) {
                e.setCancelled(true);
                return;
            }
        }
    }

    // ---------------- /withdrawheart ----------------

    /** Hide /withdrawheart from tab-complete while lifesteal is off. */
    @EventHandler
    public void onCommandList(PlayerCommandSendEvent e) {
        if (!enabled()) e.getCommands().removeIf(c -> c.equals("withdrawheart") || c.equals("smptools:withdrawheart"));
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "<red>Only players can use this.");
            return true;
        }
        if (!enabled()) {
            plugin.msg(p, "<red>Lifesteal is disabled.");
            return true;
        }
        int amount = 1;
        if (args.length > 0) {
            try {
                amount = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                plugin.msg(p, "<red>Usage: /" + label + " [amount]");
                return true;
            }
        }
        if (amount < 1) {
            plugin.msg(p, "<red>The amount must be at least 1.");
            return true;
        }
        AttributeInstance attr = Compat.maxHealthAttribute(p);
        if (attr == null) return true;
        int hearts = (int) (attr.getBaseValue() / 2);
        if (amount >= hearts) {
            plugin.msg(p, "<red>You only have " + hearts + " hearts and must keep at least 1.");
            return true;
        }
        attr.setBaseValue(attr.getBaseValue() - amount * 2.0);
        if (p.getHealth() > attr.getValue()) p.setHealth(attr.getValue());
        give(p, heartItem(amount));
        plugin.msg(p, "<gray>You withdrew <red>" + amount + " heart" + (amount == 1 ? "" : "s") + "<gray>. You now have <red>" + (hearts - amount) + "<gray>.");
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        return args.length == 1 ? List.of("1", "2", "5") : List.of();
    }

    /** Used by /smptools revive: bring a player back up to the unban hearts. */
    public void restoreHearts(Player p) {
        AttributeInstance attr = Compat.maxHealthAttribute(p);
        double hearts = 2.0 * Math.max(1, plugin.getConfig().getInt("lifesteal.unban-hearts", 3));
        if (attr != null && attr.getBaseValue() < hearts) attr.setBaseValue(hearts);
    }

    // ---------------- stealing ----------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        if (!enabled()) return;
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;
        double step = stepHealth();
        int stepHearts = (int) (step / 2);

        // Killer gains the hearts; if already at max they drop as items instead.
        AttributeInstance k = Compat.maxHealthAttribute(killer);
        if (k != null && k.getBaseValue() + step <= maxHealth()) {
            k.setBaseValue(k.getBaseValue() + step);
            plugin.msg(killer, "<green>You stole " + stepHearts + " heart" + (stepHearts == 1 ? "" : "s") + " from " + victim.getName() + "!");
        } else if (plugin.getConfig().getBoolean("lifesteal.drop-heart-when-full", true)) {
            Location at = victim.getLocation();
            at.getWorld().dropItemNaturally(at, heartItem(stepHearts));
            plugin.msg(killer, "<yellow>You're at max hearts, so the heart dropped as an item.");
        }

        // Victim loses the hearts; at 0 hearts they are banned forever.
        AttributeInstance v = Compat.maxHealthAttribute(victim);
        if (v == null) return;
        double left = v.getBaseValue() - step;
        if (left > 0) {
            v.setBaseValue(left);
            plugin.msg(victim, "<red>You lost " + stepHearts + " heart" + (stepHearts == 1 ? "" : "s") + " to " + killer.getName() + ".");
            return;
        }
        if (victim.hasPermission(SMPTools.PERM_BYPASS)) {
            v.setBaseValue(2);
            return;
        }
        // If an admin unbans them later, they come back with this many hearts.
        v.setBaseValue(2.0 * Math.max(1, plugin.getConfig().getInt("lifesteal.unban-hearts", 3)));
        String reason = plugin.getConfig().getString("lifesteal.ban-message", "You lost all your hearts.");
        plugin.broadcast("<dark_red>" + victim.getName() + " lost all their hearts and has been banned!");
        Bukkit.getScheduler().runTask(plugin, () -> victim.ban(reason, (Date) null, "SMPTools", true));
    }
}
