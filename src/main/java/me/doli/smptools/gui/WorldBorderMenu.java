package me.doli.smptools.gui;

import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Edit the world border settings (saved under "world-border" in config.yml), then press Apply.
 * The Nether gets the same border at 1/8 the size and coordinates.
 */
public final class WorldBorderMenu extends Menu {

    private static final int SIZE = 0, TIME = 1, CENTER = 2, NETHER = 3, APPLY = 4;
    private static final String P = "world-border.";

    public WorldBorderMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>World Border");
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    private int size() {
        return Math.max(16, cfg().getInt(P + "size", 10000));
    }

    private int time() {
        return Math.max(0, cfg().getInt(P + "time", 0));
    }

    private double cx() {
        return cfg().getDouble(P + "center-x", 0);
    }

    private double cz() {
        return cfg().getDouble(P + "center-z", 0);
    }

    private boolean nether() {
        return cfg().getBoolean(P + "nether", true);
    }

    private void set(String key, Object value) {
        cfg().set(P + key, value);
        plugin.saveConfig();
        render();
    }

    @Override
    protected int entryCount() {
        return 5;
    }

    @Override
    protected ItemStack entry(int index) {
        boolean edit = canEdit();
        return switch (index) {
            case SIZE -> Text.item(Material.MAP, "<aqua>Size: <white>" + size() + " blocks", edit ? List.of(
                    "<gray>Width of the border, side to side.",
                    "",
                    "<yellow>Left-click: <white>+100  <yellow>Right-click: <white>-100",
                    "<yellow>Shift-click: <white>±1000") : List.of("<dark_gray>View only"), false);
            case TIME -> Text.item(Material.CLOCK, "<aqua>Move time: <white>"
                    + (time() == 0 ? "instant" : Text.formatTime(time())), edit ? List.of(
                    "<gray>How long the border takes to shrink or grow",
                    "<gray>to the new size. Good for events.",
                    "",
                    "<yellow>Left-click: <white>+10s  <yellow>Right-click: <white>-10s",
                    "<yellow>Shift-click: <white>±1m") : List.of("<dark_gray>View only"), false);
            case CENTER -> Text.item(Material.COMPASS, "<aqua>Center: <white>" + (int) cx() + ", " + (int) cz(), edit ? List.of(
                    "",
                    "<yellow>Click to set it to where you stand") : List.of("<dark_gray>View only"), false);
            case NETHER -> Text.item(Material.NETHERRACK, (nether() ? "<green>" : "<red>") + "Nether border",
                    List.of("<gray>Also set the Nether border (1/8 of the size).",
                            "",
                            nether() ? "<green>● Enabled" : "<red>● Disabled"), nether());
            default -> Text.item(Material.LIME_CONCRETE, "<green><bold>Apply", List.of(
                    "<gray>Set the border to " + size() + " blocks",
                    "<gray>around " + (int) cx() + ", " + (int) cz()
                            + (time() == 0 ? " right now." : " over " + Text.formatTime(time()) + "."),
                    "",
                    edit ? "<yellow>Click to apply" : "<dark_gray>View only"), true);
        };
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        ClickType click = e.getClick();
        int sign = click.isRightClick() ? -1 : 1;
        switch (index) {
            case SIZE -> set("size", Math.max(16, size() + sign * (click.isShiftClick() ? 1000 : 100)));
            case TIME -> set("time", Math.max(0, time() + sign * (click.isShiftClick() ? 60 : 10)));
            case CENTER -> {
                Location loc = viewer.getLocation();
                // Store overworld coordinates even when standing in the Nether.
                double scale = loc.getWorld().getEnvironment() == World.Environment.NETHER ? 8 : 1;
                cfg().set(P + "center-x", Math.floor(loc.getX() * scale) + 0.5);
                set("center-z", Math.floor(loc.getZ() * scale) + 0.5);
            }
            case NETHER -> set("nether", !nether());
            default -> apply();
        }
    }

    @SuppressWarnings("deprecation")
    private static void move(WorldBorder border, double x, double z, double size, int seconds) {
        border.setCenter(x, z);
        if (seconds > 0) border.setSize(size, seconds);
        else border.setSize(size);
    }

    private void apply() {
        int size = size(), time = time();
        for (World w : Bukkit.getWorlds()) {
            switch (w.getEnvironment()) {
                case NORMAL -> move(w.getWorldBorder(), cx(), cz(), size, time);
                case NETHER -> {
                    if (nether()) move(w.getWorldBorder(), cx() / 8, cz() / 8, Math.max(16, size / 8.0), time);
                }
                default -> {
                }
            }
        }
        plugin.broadcast(time == 0
                ? "<yellow>The world border is now <white>" + size + "<yellow> blocks wide."
                : "<yellow>The world border is moving to <white>" + size + "<yellow> blocks over <white>"
                        + Text.formatTime(time).toLowerCase(Locale.ROOT) + "<yellow>.");
    }

    @Override
    protected ItemStack infoItem() {
        World overworld = Bukkit.getWorlds().get(0);
        return Text.item(Material.FILLED_MAP, "<gold>World Border", List.of(
                "<gray>Right now: <white>" + (int) overworld.getWorldBorder().getSize() + " blocks",
                "",
                "<gray>Change the settings, then press Apply."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
