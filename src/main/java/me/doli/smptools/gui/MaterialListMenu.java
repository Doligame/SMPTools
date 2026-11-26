package me.doli.smptools.gui;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Used for Blocked Items and Recipe Blocker. */
public final class MaterialListMenu extends Menu {

    private final Feature feature;

    public MaterialListMenu(SMPTools plugin, Player viewer, Feature feature) {
        super(plugin, viewer, "<dark_gray>" + feature.displayName());
        this.feature = feature;
    }

    private List<Material> list() {
        return new ArrayList<>(plugin.features().materials(feature));
    }

    @Override
    protected int entryCount() {
        return list().size();
    }

    @Override
    protected ItemStack entry(int index) {
        Material m = list().get(index);
        List<String> lore = new ArrayList<>();
        lore.add("<red>● Blocked");
        if (canEdit()) {
            lore.add("");
            lore.add("<yellow>Click to remove");
        }
        Material icon = m.isItem() ? m : Material.BARRIER;
        return Text.item(icon, "<white>" + Text.pretty(m.name()), lore, false);
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        Material m = list().get(index);
        plugin.features().toggleMaterial(feature, m);
        plugin.msg(viewer, "<gray>Removed <white>" + Text.pretty(m.name()) + "<gray> from " + feature.displayName() + ".");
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
        if (plugin.features().materials(feature).contains(m)) {
            plugin.msg(viewer, "<gray>That item is already in the list.");
            return;
        }
        plugin.features().toggleMaterial(feature, m);
        plugin.msg(viewer, "<gray>Added <white>" + Text.pretty(m.name()) + "<gray> to " + feature.displayName() + ".");
    }

    @Override
    protected ItemStack infoItem() {
        String what = feature == Feature.RECIPE_BLOCKER
                ? "<gray>These items can't be crafted."
                : "<gray>These items can't be used, placed, crafted or picked up.";
        return Text.item(feature.icon(), "<gold>" + feature.displayName(), List.of(
                what,
                "",
                "<yellow>Click an item in your inventory to add it."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
