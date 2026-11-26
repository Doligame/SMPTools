package me.doli.smptools.command;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import io.papermc.paper.ban.BanListType;
import me.doli.smptools.gui.MainMenu;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SMPToolsCommand implements TabExecutor {

    private final SMPTools plugin;

    public SMPToolsCommand(SMPTools plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                plugin.msg(sender, "<red>Only players can open the menu. Try /" + label + " help");
                return true;
            }
            if (!p.hasPermission(SMPTools.PERM_ADMIN) && !plugin.features().on(Feature.PLAYER_MENU_VIEW)) {
                plugin.msg(p, "<red>You don't have permission to open this menu.");
                return true;
            }
            new MainMenu(plugin, p).open();
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                if (!admin(sender)) return true;
                plugin.reload();
                plugin.msg(sender, "<green>Config reloaded.");
            }
            case "protection" -> {
                if (!(sender instanceof Player p)) {
                    plugin.msg(sender, "<red>Only players can use this.");
                    return true;
                }
                if (args.length < 2 || !args[1].equalsIgnoreCase("off")) {
                    long left = plugin.combat().protectionLeft(p);
                    plugin.msg(p, left > 0
                            ? "<gray>You have <yellow>" + me.doli.smptools.util.Text.formatTime(left) + "<gray> of PvP protection left. Use <yellow>/" + label + " protection off<gray> to end it."
                            : "<gray>You don't have PvP protection.");
                    return true;
                }
                plugin.combat().setProtection(p, 0);
                plugin.msg(p, "<gray>Your PvP protection has been removed.");
            }
            case "revive" -> {
                if (!admin(sender)) return true;
                if (args.length < 2) {
                    plugin.msg(sender, "<red>Usage: /" + label + " revive <player>");
                    return true;
                }
                @SuppressWarnings("deprecation")
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                boolean dead = plugin.data().isDead(target.getUniqueId());
                boolean banned = target.isBanned();
                if (!dead && !banned) {
                    plugin.msg(sender, "<red>That player isn't dead or banned.");
                    return true;
                }
                if (banned) Bukkit.getBanList(BanListType.PROFILE).pardon(target.getPlayerProfile());
                plugin.data().setDead(target.getUniqueId(), false);
                Player online = target.getPlayer();
                if (online != null) {
                    if (dead) {
                        online.teleport(online.getRespawnLocation() != null ? online.getRespawnLocation() : online.getWorld().getSpawnLocation());
                        online.setGameMode(GameMode.SURVIVAL);
                    }
                    plugin.lifesteal().restoreHearts(online);
                    plugin.msg(online, "<green>You have been revived!");
                } else {
                    // Applied on their next join (game mode + hearts).
                    plugin.data().addRevive(target.getUniqueId());
                }
                plugin.msg(sender, "<green>Revived " + target.getName() + ".");
            }
            default -> help(sender, label);
        }
        return true;
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission(SMPTools.PERM_ADMIN)) return true;
        plugin.msg(sender, "<red>You don't have permission.");
        return false;
    }

    private void help(CommandSender sender, String label) {
        plugin.msg(sender, "<gray>Commands:");
        sender.sendMessage(me.doli.smptools.util.Text.c("<yellow>/" + label + " <gray>- open the settings menu"));
        sender.sendMessage(me.doli.smptools.util.Text.c("<yellow>/" + label + " protection [off] <gray>- your PvP protection"));
        if (sender.hasPermission(SMPTools.PERM_ADMIN)) {
            sender.sendMessage(me.doli.smptools.util.Text.c("<yellow>/" + label + " reload <gray>- reload config.yml"));
            sender.sendMessage(me.doli.smptools.util.Text.c("<yellow>/" + label + " revive <player> <gray>- unban / revive a player and give back hearts"));
        }
        plugin.sendDiscord(sender);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("protection", "help"));
            if (sender.hasPermission(SMPTools.PERM_ADMIN)) options.addAll(List.of("reload", "revive"));
            for (String o : options) if (o.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(o);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("protection")) {
            out.add("off");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("revive")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getGameMode() == GameMode.SPECTATOR) out.add(p.getName());
            for (OfflinePlayer p : Bukkit.getBannedPlayers()) if (p.getName() != null) out.add(p.getName());
        }
        return out;
    }
}
