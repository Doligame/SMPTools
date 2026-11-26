package me.doli.smptools.gui;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ItemLimitMenu extends Menu {

    public ItemLimitMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>Item Limit");
    }

    private List<Map.Entry<Material, Integer>> list() {
        return new ArrayList<>(plugin.features().itemLimits().entrySet());
    }

    @Override
    protected int entryCount() {
        return plugin.features().itemLimits().size();
    }

    @Override
    protected ItemStack entry(int index) {
        Map.Entry<Material, Integer> e = list().get(index);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Max per player: <yellow>" + e.getValue());
        if (canEdit()) {
            lore.add("");
            lore.add("<yellow>Left-click: <white>+1  <yellow>Right-click: <white>-1");
            lore.add("<yellow>Shift-left: <white>+10  <yellow>Shift-right: <white>remove");
        }
        Material icon = e.getKey().isItem() ? e.getKey() : Material.BARRIER;
        ItemStack item = Text.item(icon, "<white>" + Text.pretty(e.getKey().name()), lore, false);
        item.setAmount(Math.max(1, Math.min(e.getValue(), item.getMaxStackSize())));
        return item;
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        Map.Entry<Material, Integer> entry = list().get(index);
        ClickType click = e.getClick();
        int value = entry.getValue();
        if (click == ClickType.SHIFT_RIGHT) {
            plugin.features().setLimit(entry.getKey(), -1);
            plugin.msg(viewer, "<gray>Removed the limit for <white>" + Text.pretty(entry.getKey().name()) + "<gray>.");
            return;
        }
        if (click == ClickType.SHIFT_LEFT) value += 10;
        else if (click.isRightClick()) value = Math.max(0, value - 1);
        else value += 1;
        plugin.features().setLimit(entry.getKey(), value);
    }

    @Override
    public void clickBottom(InventoryClickEvent e) {
        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType().isAir()) return;
        if (!canEdit()) {
            noPermission();
            return;
        }
        Material m = item.getType();
        if (plugin.features().itemLimits().containsKey(m)) {
            plugin.msg(viewer, "<gray>That item already has a limit.");
            return;
        }
        plugin.features().setLimit(m, 1);
        plugin.msg(viewer, "<gray>Added a limit for <white>" + Text.pretty(m.name()) + "<gray>. Adjust it in the menu.");
    }

    @Override
    protected ItemStack infoItem() {
        return Text.item(Material.HOPPER, "<gold>Item Limit", List.of(
                "<gray>Players can't carry more than the limit.",
                "<gray>Extra items are dropped.",
                "",
                "<yellow>Click an item in your inventory to add it."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
