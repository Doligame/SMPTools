package me.doli.smptools.gui;

import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A paged 54-slot menu. Slots 0-44 hold entries, the bottom row holds navigation.
 */
public abstract class Menu implements InventoryHolder {

    protected static final int PER_PAGE = 45;
    private static final int SLOT_BACK = 45, SLOT_PREV = 48, SLOT_INFO = 49, SLOT_NEXT = 50, SLOT_CLOSE = 53;

    protected final SMPTools plugin;
    protected final Player viewer;
    private final Inventory inventory;
    protected int page;

    protected Menu(SMPTools plugin, Player viewer, String title) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, 54, Text.c(title));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    protected boolean canEdit() {
        return viewer.hasPermission(SMPTools.PERM_ADMIN);
    }

    public void open() {
        render();
        viewer.openInventory(inventory);
    }

    // ---- to implement ----

    protected abstract int entryCount();

    protected abstract ItemStack entry(int index);

    protected abstract void clickEntry(int index, InventoryClickEvent e);

    protected abstract ItemStack infoItem();

    /** Return null if the menu has no back button. */
    protected Menu backMenu() {
        return null;
    }

    /** Click in the player's own inventory while this menu is open. */
    public void clickBottom(InventoryClickEvent e) {
    }

    // ---- rendering ----

    public void render() {
        inventory.clear();
        int count = entryCount();
        int pages = Math.max(1, (count + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < count; i++) {
            inventory.setItem(i, entry(start + i));
        }
        ItemStack filler = Text.item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of(), false);
        for (int i = 45; i < 54; i++) inventory.setItem(i, filler);
        if (backMenu() != null) inventory.setItem(SLOT_BACK, Text.item(Material.ARROW, "<yellow>Back", List.of(), false));
        if (page > 0) inventory.setItem(SLOT_PREV, Text.item(Material.SPECTRAL_ARROW, "<yellow>Previous Page", List.of("<gray>Page " + page + "/" + pages), false));
        if (page < pages - 1) inventory.setItem(SLOT_NEXT, Text.item(Material.SPECTRAL_ARROW, "<yellow>Next Page", List.of("<gray>Page " + (page + 2) + "/" + pages), false));
        inventory.setItem(SLOT_INFO, infoItem());
        inventory.setItem(SLOT_CLOSE, Text.item(Material.BARRIER, "<red>Close", List.of(), false));
    }

    public void clickTop(InventoryClickEvent e) {
        int slot = e.getRawSlot();
        if (slot < PER_PAGE) {
            int index = page * PER_PAGE + slot;
            if (index < entryCount()) clickEntry(index, e);
            return;
        }
        switch (slot) {
            case SLOT_BACK -> {
                Menu back = backMenu();
                if (back != null) back.open();
            }
            case SLOT_PREV -> {
                if (page > 0) {
                    page--;
                    render();
                }
            }
            case SLOT_NEXT -> {
                if ((page + 1) * PER_PAGE < entryCount()) {
                    page++;
                    render();
                }
            }
            case SLOT_CLOSE -> viewer.closeInventory();
            default -> {
            }
        }
    }

    protected void noPermission() {
        plugin.msg(viewer, "<red>You can only view these settings.");
    }
}
