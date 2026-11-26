package me.doli.smptools.gui;

import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class EnchantMenu extends Menu {

    private final List<Enchantment> enchants = new ArrayList<>();

    public EnchantMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>Enchant Blocker");
        for (Enchantment e : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) enchants.add(e);
        enchants.sort(Comparator.comparing(e -> e.getKey().getKey()));
    }

    @Override
    protected int entryCount() {
        return enchants.size();
    }

    @Override
    protected ItemStack entry(int index) {
        Enchantment ench = enchants.get(index);
        boolean blocked = plugin.features().blockedEnchants().contains(ench.getKey());
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + ench.getKey());
        lore.add("");
        lore.add(blocked ? "<red>● Blocked" : "<green>● Allowed");
        if (canEdit()) {
            lore.add("");
            lore.add("<yellow>Click to " + (blocked ? "<green>allow" : "<red>block"));
        }
        return Text.item(blocked ? Material.BOOK : Material.ENCHANTED_BOOK,
                (blocked ? "<red>" : "<green>") + Text.pretty(ench.getKey().getKey()), lore, false);
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        plugin.features().toggleEnchant(enchants.get(index).getKey());
    }

    @Override
    protected ItemStack infoItem() {
        return Text.item(Material.ENCHANTING_TABLE, "<gold>Enchant Blocker", List.of(
                "<gray>Blocked enchantments can't be obtained from",
                "<gray>enchanting tables, anvils, loot, fishing or villagers."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
