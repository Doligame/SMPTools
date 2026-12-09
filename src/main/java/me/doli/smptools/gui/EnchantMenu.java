package me.doli.smptools.gui;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.doli.smptools.FeatureManager;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Per enchantment: allowed, capped at a lower level, or blocked. */
public final class EnchantMenu extends Menu {

    private final List<Enchantment> enchants = new ArrayList<>();

    public EnchantMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>Enchant Limits");
        for (Enchantment e : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) enchants.add(e);
        enchants.sort(Comparator.comparing(e -> e.getKey().getKey()));
    }

    /** Highest level players can get: 0 = blocked. */
    private int allowed(Enchantment ench) {
        FeatureManager fm = plugin.features();
        if (fm.blockedEnchants().contains(ench.getKey())) return 0;
        Integer limit = fm.enchantLimits().get(ench.getKey());
        return limit == null ? ench.getMaxLevel() : Math.min(limit, ench.getMaxLevel());
    }

    @Override
    protected int entryCount() {
        return enchants.size();
    }

    @Override
    protected ItemStack entry(int index) {
        Enchantment ench = enchants.get(index);
        int max = ench.getMaxLevel();
        int level = allowed(ench);
        String status;
        String color;
        if (level == 0) {
            status = "<red>● Blocked";
            color = "<red>";
        } else if (level < max) {
            status = "<gold>● Max level " + roman(level) + " <dark_gray>(normally " + roman(max) + ")";
            color = "<gold>";
        } else {
            status = "<green>● Allowed <dark_gray>(up to " + roman(max) + ")";
            color = "<green>";
        }
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + ench.getKey());
        lore.add("");
        lore.add(status);
        if (canEdit()) {
            lore.add("");
            lore.add("<yellow>Left-click: <white>lower the max level");
            lore.add("<yellow>Right-click: <white>raise it");
            lore.add("<dark_gray>Lowering it past I blocks the enchant.");
        }
        return Text.item(level == 0 ? Material.BOOK : Material.ENCHANTED_BOOK,
                color + Text.pretty(ench.getKey().getKey()), lore, false);
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        Enchantment ench = enchants.get(index);
        int level = allowed(ench) + (e.getClick().isRightClick() ? 1 : -1);
        level = Math.max(0, Math.min(ench.getMaxLevel(), level));
        plugin.features().setEnchantRule(ench.getKey(), level, ench.getMaxLevel());
    }

    private static String roman(int n) {
        String[] r = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    @Override
    protected ItemStack infoItem() {
        return Text.item(Material.ENCHANTING_TABLE, "<gold>Enchant Limits", List.of(
                "<gray>Block an enchantment or cap its level.",
                "<gray>Applies to enchanting tables, anvils, loot,",
                "<gray>fishing and villager trades."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
