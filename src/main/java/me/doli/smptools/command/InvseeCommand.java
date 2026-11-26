package me.doli.smptools.command;

import me.doli.smptools.SMPTools;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** /invsee &lt;player&gt; [ender]. Editing requires smptools.invsee.edit. */
public final class InvseeCommand implements TabExecutor, Listener {

    private final SMPTools plugin;
    private final Set<UUID> viewOnly = new HashSet<>();

    public InvseeCommand(SMPTools plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "<red>Only players can use this.");
            return true;
        }
        if (args.length == 0) {
            plugin.msg(p, "<red>Usage: /" + label + " <player> [ender]");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            plugin.msg(p, "<red>That player is not online.");
            return true;
        }
        boolean ender = args.length > 1 && args[1].equalsIgnoreCase("ender");
        p.openInventory(ender ? target.getEnderChest() : target.getInventory());
        if (!p.hasPermission("smptools.invsee.edit")) viewOnly.add(p.getUniqueId());
        plugin.msg(p, "<gray>Viewing " + (ender ? "ender chest" : "inventory") + " of <yellow>" + target.getName()
                + (viewOnly.contains(p.getUniqueId()) ? " <dark_gray>(view only)" : ""));
        return true;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (viewOnly.contains(e.getWhoClicked().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (viewOnly.contains(e.getWhoClicked().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        viewOnly.remove(e.getPlayer().getUniqueId());
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) out.add(p.getName());
            }
        } else if (args.length == 2) {
            out.add("ender");
        }
        return out;
    }
}
