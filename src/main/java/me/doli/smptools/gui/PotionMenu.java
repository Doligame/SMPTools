package me.doli.smptools.gui;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Per effect: allowed, blocked from level II up, or blocked completely. */
public final class PotionMenu extends Menu {

    private final List<PotionEffectType> effects = new ArrayList<>();

    public PotionMenu(SMPTools plugin, Player viewer) {
        super(plugin, viewer, "<dark_gray>Potion Blocker");
        for (PotionEffectType t : RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT)) effects.add(t);
        effects.sort(Comparator.comparing(t -> t.getKey().getKey()));
    }

    /** 0 = allowed, 1 = every level blocked, 2 = level II and up blocked. */
    private int blockedFrom(PotionEffectType type) {
        return plugin.features().blockedPotions().getOrDefault(type.getKey(), 0);
    }

    @Override
    protected int entryCount() {
        return effects.size();
    }

    @Override
    protected ItemStack entry(int index) {
        PotionEffectType type = effects.get(index);
        int from = blockedFrom(type);
        String status = switch (from) {
            case 0 -> "<green>● Allowed";
            case 1 -> "<red>● Blocked";
            default -> "<gold>● Level I only <dark_gray>(II and up blocked)";
        };
        String color = from == 0 ? "<green>" : from == 1 ? "<red>" : "<gold>";
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + type.getKey());
        lore.add("");
        lore.add(status);
        if (canEdit()) {
            lore.add("");
            lore.add("<yellow>Click: <white>Allowed → Level I only → Blocked");
        }
        return Text.item(from == 1 ? Material.GLASS_BOTTLE : Material.POTION,
                color + Text.pretty(type.getKey().getKey()), lore, false);
    }

    @Override
    protected void clickEntry(int index, InventoryClickEvent e) {
        if (!canEdit()) {
            noPermission();
            return;
        }
        PotionEffectType type = effects.get(index);
        int next = switch (blockedFrom(type)) {
            case 0 -> 2;
            case 2 -> 1;
            default -> 0;
        };
        plugin.features().setPotionBlock(type.getKey(), next);
    }

    @Override
    protected ItemStack infoItem() {
        return Text.item(Material.BREWING_STAND, "<gold>Potion Blocker", List.of(
                "<gray>Blocked effects don't work from potions,",
                "<gray>splash/lingering potions or tipped arrows.",
                "<gray>Beacons are not affected."
        ), false);
    }

    @Override
    protected Menu backMenu() {
        return new MainMenu(plugin, viewer);
    }
}
