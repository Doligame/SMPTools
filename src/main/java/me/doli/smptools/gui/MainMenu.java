package me.doli.smptools.gui;

import me.doli.smptools.Feature;
import me.doli.smptools.FeatureManager;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class MainMenu extends Menu {

    private final List<Feature> features = new ArrayList<>();

    public MainMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>SMPTools Settings");
        for (Feature f : Feature.values()) if (f.isAvailable()) features.add(f);
    }

    @Override
    protected int entryCount() {
        return features.size();
    }

    @Override
    protected ItemStack entry(int index) {
        Feature f = features.get(index);
        FeatureManager fm = plugin.features();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + f.description());
        lore.add("");
        boolean edit = canEdit();
        String name;
        boolean glow = false;
        switch (f.type()) {
            case TOGGLE -> {
                boolean on = fm.on(f);
                glow = on;
                name = (on ? "<green>" : "<red>") + f.displayName();
                lore.add(on ? "<green>● Enabled" : "<red>● Disabled");
                if (edit) {
                    lore.add("");
                    lore.add("<yellow>Click to " + (on ? "<red>disable" : "<green>enable"));
                }
            }
            case NUMBER -> {
                int v = fm.number(f);
                name = "<aqua>" + f.displayName();
                lore.add("<gray>Value: <yellow>" + formatNumber(f, v));
                if (f == Feature.MACE_LIMIT) lore.add("<gray>Maces crafted: <yellow>" + plugin.data().macesCrafted());
                if (edit) {
                    lore.add("");
                    lore.add("<yellow>Left-click: <white>+1  <yellow>Right-click: <white>-1");
                    lore.add("<yellow>Shift-click: <white>±10");
                    if (f == Feature.MACE_LIMIT) lore.add("<yellow>Middle/Q: <white>reset crafted counter");
                    lore.add("<dark_gray>" + (f == Feature.MACE_LIMIT ? "-1 = unlimited" : "0 = off"));
                }
            }
            case BORDER -> {
                name = "<gold>" + f.displayName();
                lore.add("<gray>Size: <yellow>" + (int) org.bukkit.Bukkit.getWorlds().get(0).getWorldBorder().getSize() + " blocks");
                lore.add("");
                lore.add("<yellow>Click to open");
            }
            default -> {
                int size = switch (f.type()) {
                    case ENCHANT_LIST -> fm.blockedEnchants().size() + fm.enchantLimits().size();
                    case POTION_MAP -> fm.blockedPotions().size();
                    case LIMIT_MAP -> fm.itemLimits().size();
                    default -> fm.materials(f).size();
                };
                glow = size > 0;
                name = "<gold>" + f.displayName();
                lore.add("<gray>Entries: <yellow>" + (size == 0 ? "none" : size));
                lore.add("");
                lore.add("<yellow>Click to open");
            }
        }
        if (!edit) {
            lore.add("");
            lore.add("<dark_gray>View only");
        }
        return Text.item(f.icon(), name, lore, glow);
    }

    private static String formatNumber(Feature f, int v) {
        if (f == Feature.MACE_LIMIT) return v < 0 ? "Unlimited" : String.valueOf(v);
        if (f == Feature.PVP_PROTECTION) return v + " minutes";
        if (f.key().endsWith("-cooldown")) return v <= 0 ? "Off" : v + "s";
        return String.valueOf(v);
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        Feature f = features.get(index);
        FeatureManager fm = plugin.features();
        switch (f.type()) {
            case TOGGLE -> {
                if (!canEdit()) {
                    noPermission();
                    return;
                }
                fm.setToggle(f, !fm.on(f));
                plugin.msg(viewer, "<gray>" + f.displayName() + " is now " + (fm.on(f) ? "<green>enabled" : "<red>disabled") + "<gray>.");
            }
            case NUMBER -> {
                if (!canEdit()) {
                    noPermission();
                    return;
                }
                ClickType click = e.getClick();
                if (f == Feature.MACE_LIMIT && (click == ClickType.MIDDLE || click == ClickType.DROP || click == ClickType.CONTROL_DROP)) {
                    plugin.data().resetMaces();
                    plugin.refreshMenus();
                    plugin.msg(viewer, "<gray>Mace crafted counter reset.");
                    return;
                }
                int step = click.isShiftClick() ? 10 : 1;
                int delta = click.isRightClick() ? -step : step;
                fm.setNumber(f, fm.number(f) + delta);
            }
            case MATERIAL_LIST -> new MaterialListMenu(plugin, viewer, f).open();
            case ENCHANT_LIST -> new EnchantMenu(plugin, viewer).open();
            case LIMIT_MAP -> new ItemLimitMenu(plugin, viewer).open();
            case POTION_MAP -> new PotionMenu(plugin, viewer).open();
            case BORDER -> new WorldBorderMenu(plugin, viewer).open();
        }
    }

    @Override
    protected ItemStack infoItem() {
        return Text.item(Material.BOOK, "<gradient:#55ff55:#00aaff>SMPTools</gradient>", List.of(
                "<gray>All your SMP settings in one place.",
                "",
                canEdit() ? "<green>You can edit these settings." : "<dark_gray>View only",
                "",
                "<#5865F2>Discord: <white>" + SMPTools.DISCORD,
                "<yellow>Click to get the link in chat"
        ), false);
    }

    @Override
    public void clickTop(InventoryClickEvent e) {
        if (e.getRawSlot() == 49) { // info book
            viewer.closeInventory();
            plugin.sendDiscord(viewer);
            return;
        }
        super.clickTop(e);
    }
}
