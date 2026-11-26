package me.doli.smptools.command;

import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/** Handles /warn, /warns and /clearwarns. */
public final class WarnCommand implements TabExecutor {

    private final SMPTools plugin;

    public WarnCommand(SMPTools plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String name = command.getName().toLowerCase();
        if (name.equals("warns") && args.length == 0 && sender instanceof Player p) {
            list(sender, p);
            return true;
        }
        if (args.length == 0) {
            plugin.msg(sender, "<red>Usage: /" + label + " <player>" + (name.equals("warn") ? " [reason]" : ""));
            return true;
        }
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            plugin.msg(sender, "<red>That player has never joined.");
            return true;
        }
        switch (name) {
            case "warns" -> {
                if (!sender.hasPermission("smptools.warn") && !(sender instanceof Player p && p.getUniqueId().equals(target.getUniqueId()))) {
                    plugin.msg(sender, "<red>You don't have permission.");
                    return true;
                }
                list(sender, target);
            }
            case "clearwarns" -> {
                plugin.data().clearWarns(target.getUniqueId());
                plugin.msg(sender, "<green>Cleared all warnings of " + target.getName() + ".");
            }
            default -> warn(sender, target, args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "No reason given");
        }
        return true;
    }

    private void warn(CommandSender sender, OfflinePlayer target, String reason) {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
        int count = plugin.data().addWarn(target.getUniqueId(), date + " | " + sender.getName() + " | " + reason);
        int max = Math.max(1, plugin.getConfig().getInt("warn.max", 3));
        plugin.msg(sender, "<gray>Warned <yellow>" + target.getName() + "<gray> (" + count + "/" + max + "): <white>" + reason);
        Player online = target.getPlayer();
        if (online != null) {
            plugin.msg(online, "<red>You have been warned (" + count + "/" + max + "): <white>" + reason);
        }
        if (count >= max) {
            String cmd = plugin.getConfig().getString("warn.punishment-command", "");
            if (cmd != null && !cmd.isBlank()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd
                        .replace("{player}", String.valueOf(target.getName()))
                        .replace("{max}", String.valueOf(max))
                        .replace("{reason}", reason));
            }
            if (plugin.getConfig().getBoolean("warn.reset-after-punishment", true)) {
                plugin.data().clearWarns(target.getUniqueId());
            }
            plugin.msg(sender, "<red>" + target.getName() + " reached " + max + " warnings and was punished.");
        }
    }

    private void list(CommandSender sender, OfflinePlayer target) {
        List<String> warns = plugin.data().warns(target.getUniqueId());
        if (warns.isEmpty()) {
            plugin.msg(sender, "<gray>" + target.getName() + " has no warnings.");
            return;
        }
        plugin.msg(sender, "<gray>Warnings of <yellow>" + target.getName() + "<gray> (" + warns.size() + "):");
        int i = 1;
        for (String w : warns) sender.sendMessage(Text.c("<dark_gray>" + (i++) + ". <white>" + w.replace("<", "\\<")));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) out.add(p.getName());
            }
        }
        return out;
    }
}
