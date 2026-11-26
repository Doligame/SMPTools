package me.doli.smptools.feature;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.event.player.PlayerPurchaseEvent;
import io.papermc.paper.event.player.PlayerTradeEvent;
import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Villager pickup: sneak + right-click a villager (empty hand) to turn it into a villager head
 * that stores ALL of its data (trades, level, profession, XP, gossip, name...). Place the head
 * to get the exact same villager back.
 * Also handles insta restock.
 */
public final class VillagerListener implements Listener {

    /** Official MHF_Villager skin (verified against Mojang's session server). */
    private static final String VILLAGER_SKIN =
            "http://textures.minecraft.net/texture/b4bd832813ac38e68648938d7a32f6ba29801aaf317404367f214b78b4d4754c";
    private static final UUID HEAD_PROFILE_ID = UUID.fromString("bd482739-767c-45dc-a1f8-c33c40530952");

    private final SMPTools plugin;
    private final NamespacedKey dataKey;
    private final NamespacedKey idKey;
    private final NamespacedKey maxUsesKey;

    public VillagerListener(SMPTools plugin) {
        this.plugin = plugin;
        this.dataKey = new NamespacedKey(plugin, "villager_data");
        this.idKey = new NamespacedKey(plugin, "villager_item_id");
        this.maxUsesKey = new NamespacedKey(plugin, "original_max_uses");
    }

    // ---------------- pickup ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Entity target = e.getRightClicked();

        if (target instanceof Villager v && plugin.features().on(Feature.VILLAGER_PICKUP)
                && p.isSneaking() && p.getInventory().getItemInMainHand().getType().isAir()) {
            e.setCancelled(true);
            pickup(p, v);
            return;
        }

        if (target instanceof AbstractVillager v) {
            if (plugin.features().on(Feature.INSTA_RESTOCK)) unlock(v);
            else restore(v);
        }
    }

    @SuppressWarnings("deprecation")
    private void pickup(Player p, Villager v) {
        if (v.isTrading()) {
            p.sendActionBar(Text.c("<red>Someone is trading with that villager."));
            return;
        }
        v.eject();
        v.leaveVehicle();
        if (v.isLeashed()) v.setLeashHolder(null);

        byte[] data;
        try {
            data = Bukkit.getUnsafe().serializeEntity(v);
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not save villager: " + t.getMessage());
            p.sendActionBar(Text.c("<red>That villager can't be picked up."));
            return;
        }
        ItemStack head = createHead(v, data);
        v.remove();
        for (ItemStack left : p.getInventory().addItem(head).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), left);
        }
        p.sendActionBar(Text.c("<green>Picked up the villager. Place the head to put it back."));
    }

    private ItemStack createHead(Villager v, byte[] data) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        PlayerProfile profile = Bukkit.createProfile(HEAD_PROFILE_ID, "MHF_Villager");
        try {
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(VILLAGER_SKIN).toURL());
            profile.setTextures(textures);
        } catch (MalformedURLException ignored) {
        }
        meta.setPlayerProfile(profile);

        Component custom = v.customName();
        String name = custom != null
                ? PlainTextComponentSerializer.plainText().serialize(custom).replace("<", "\\<")
                : "Villager";
        meta.displayName(Text.c("<green>" + name));

        List<Component> lore = new ArrayList<>();
        String profession = Text.pretty(v.getProfession().getKey().getKey());
        lore.add(Text.c("<gray>Profession: <white>" + profession));
        lore.add(Text.c("<gray>Level: <white>" + v.getVillagerLevel()));
        lore.add(Text.c("<gray>Type: <white>" + Text.pretty(v.getVillagerType().getKey().getKey())));
        if (!v.isAdult()) lore.add(Text.c("<gray>Baby"));
        List<MerchantRecipe> recipes = v.getRecipes();
        if (!recipes.isEmpty()) {
            lore.add(Component.empty());
            lore.add(Text.c("<gray>Trades:"));
            int shown = 0;
            for (MerchantRecipe r : recipes) {
                if (shown++ >= 6) {
                    lore.add(Text.c("<dark_gray>... and " + (recipes.size() - 6) + " more"));
                    break;
                }
                ItemStack out = r.getResult();
                lore.add(Text.c("<dark_gray>- <white>" + out.getAmount() + "x " + Text.pretty(out.getType().name())));
            }
        }
        lore.add(Component.empty());
        lore.add(Text.c("<yellow>Place this head to release the villager."));
        meta.lore(lore);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(dataKey, PersistentDataType.BYTE_ARRAY, data);
        pdc.set(idKey, PersistentDataType.STRING, UUID.randomUUID().toString()); // never stacks
        head.setItemMeta(meta);
        return head;
    }

    // ---------------- release ----------------

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlace(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        if (item.getType() != Material.PLAYER_HEAD || !item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        byte[] data = meta.getPersistentDataContainer().get(dataKey, PersistentDataType.BYTE_ARRAY);
        if (data == null) return;
        // Never place the head itself as a block.
        boolean blockedByOther = e.isCancelled() || !e.canBuild();
        e.setCancelled(true);
        if (blockedByOther) return;

        Player p = e.getPlayer();
        Location loc = e.getBlockPlaced().getLocation().add(0.5, 0, 0.5);
        loc.setYaw(p.getLocation().getYaw() + 180);
        Entity entity;
        try {
            entity = Bukkit.getUnsafe().deserializeEntity(data, loc.getWorld(), false);
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not restore villager: " + t.getMessage());
            p.sendActionBar(Text.c("<red>Could not release the villager."));
            return;
        }
        if (!entity.spawnAt(loc, CreatureSpawnEvent.SpawnReason.CUSTOM)) {
            p.sendActionBar(Text.c("<red>The villager can't be released here."));
            return;
        }
        ItemStack hand = e.getHand() == EquipmentSlot.OFF_HAND
                ? p.getInventory().getItemInOffHand()
                : p.getInventory().getItemInMainHand();
        hand.setAmount(hand.getAmount() - 1);
        p.sendActionBar(Text.c("<green>Villager released."));
    }

    // ---------------- insta restock ----------------

    /**
     * The client counts trade uses on its own and shows "out of stock" once it reaches max uses,
     * even if the server never counts them. So while the trade screen is open every trade gets a
     * practically unlimited max uses; the real values are kept on the villager and put back on close.
     */
    private static final int UNLIMITED = 1_000_000;

    private void unlock(AbstractVillager v) {
        PersistentDataContainer pdc = v.getPersistentDataContainer();
        int[] stored = pdc.get(maxUsesKey, PersistentDataType.INTEGER_ARRAY);
        if (stored == null) stored = new int[0];
        List<MerchantRecipe> recipes = v.getRecipes();
        if (stored.length < recipes.size()) {
            int old = stored.length;
            stored = Arrays.copyOf(stored, recipes.size());
            for (int i = old; i < recipes.size(); i++) {
                int max = recipes.get(i).getMaxUses();
                stored[i] = max >= UNLIMITED ? 12 : max;
            }
            pdc.set(maxUsesKey, PersistentDataType.INTEGER_ARRAY, stored);
        }
        for (MerchantRecipe r : recipes) {
            r.setUses(0);
            r.setMaxUses(UNLIMITED);
        }
    }

    private void restore(AbstractVillager v) {
        PersistentDataContainer pdc = v.getPersistentDataContainer();
        int[] stored = pdc.get(maxUsesKey, PersistentDataType.INTEGER_ARRAY);
        if (stored == null) return;
        List<MerchantRecipe> recipes = v.getRecipes();
        for (int i = 0; i < recipes.size() && i < stored.length; i++) {
            recipes.get(i).setMaxUses(stored[i]);
            recipes.get(i).setUses(0);
        }
        pdc.remove(maxUsesKey);
    }

    @EventHandler
    public void onPurchase(PlayerPurchaseEvent e) {
        if (!plugin.features().on(Feature.INSTA_RESTOCK)) return;
        e.setIncreaseTradeUses(false);
        // Trades added by a level-up during this session also need to be unlimited.
        if (e instanceof PlayerTradeEvent trade) unlock(trade.getVillager());
    }

    @EventHandler
    public void onCloseTrade(InventoryCloseEvent e) {
        if (e.getInventory() instanceof MerchantInventory inv && inv.getMerchant() instanceof AbstractVillager v) {
            restore(v);
        }
    }
}
