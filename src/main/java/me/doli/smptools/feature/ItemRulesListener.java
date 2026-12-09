package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.FeatureManager;
import me.doli.smptools.SMPTools;
import me.doli.smptools.gui.Menu;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Netherite, mace limit, totems, pearls, blocked items/recipes/enchants, item limits. */
public final class ItemRulesListener implements Listener {

    private final SMPTools plugin;
    private final Map<UUID, Long> lastNotice = new HashMap<>();

    public ItemRulesListener(SMPTools plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::enforce, 20L, 20L);
    }

    private FeatureManager f() {
        return plugin.features();
    }

    private void notice(Player p, String text) {
        long now = System.currentTimeMillis();
        Long last = lastNotice.get(p.getUniqueId());
        if (last != null && now - last < 1500) return;
        lastNotice.put(p.getUniqueId(), now);
        p.sendActionBar(Text.c(text));
    }

    // ---------------- material helpers ----------------

    public static boolean isNetheriteArmor(Material m) {
        String n = m.name();
        return n.startsWith("NETHERITE_") && (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE")
                || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS"));
    }

    public static boolean isNetheriteTool(Material m) {
        String n = m.name();
        return n.startsWith("NETHERITE_") && (n.endsWith("_SWORD") || n.endsWith("_AXE") || n.endsWith("_PICKAXE")
                || n.endsWith("_SHOVEL") || n.endsWith("_HOE") || n.endsWith("_SPEAR"));
    }

    /** Why this result can't be made, or null if it can. */
    private String blockedResult(Material m) {
        if (f().materials(Feature.BLOCKED_ITEMS).contains(m)) return "That item is blocked.";
        if (f().materials(Feature.RECIPE_BLOCKER).contains(m)) return "That recipe is blocked.";
        if (isNetheriteArmor(m) && !f().on(Feature.NETHERITE_ARMOR)) return "Netherite armor is disabled.";
        if (isNetheriteTool(m) && !f().on(Feature.NETHERITE_TOOLS)) return "Netherite tools are disabled.";
        if (m == Material.MACE) {
            int limit = f().number(Feature.MACE_LIMIT);
            if (limit >= 0 && plugin.data().macesCrafted() >= limit) return "The mace crafting limit has been reached.";
        }
        return null;
    }

    private boolean bypass(Object viewer) {
        return viewer instanceof Player p && p.hasPermission(SMPTools.PERM_BYPASS);
    }

    // ---------------- crafting / smithing ----------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareCraft(PrepareItemCraftEvent e) {
        ItemStack result = e.getInventory().getResult();
        if (result == null || bypass(e.getView().getPlayer())) return;
        if (blockedResult(result.getType()) != null) e.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        ItemStack result = e.getRecipe().getResult();
        Material type = result.getType();
        if (!bypass(e.getWhoClicked())) {
            String reason = blockedResult(type);
            if (reason != null) {
                e.setCancelled(true);
                if (e.getWhoClicked() instanceof Player p) notice(p, "<red>" + reason);
                return;
            }
        }
        if (type == Material.MACE) countMace();
    }

    private void countMace() {
        plugin.data().addMaceCrafted();
        int limit = f().number(Feature.MACE_LIMIT);
        if (limit >= 0) {
            plugin.broadcast("<gray>A mace has been crafted! <yellow>(" + plugin.data().macesCrafted() + "/" + limit + ")");
        }
        plugin.refreshMenus();
    }

    /** Crafters (auto crafters) don't fire the normal crafting events. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent e) {
        Material type = e.getResult().getType();
        if (blockedResult(type) != null) {
            e.setCancelled(true);
            return;
        }
        if (type == Material.MACE) countMace();
    }

    // ---------------- blocked items in any inventory (chests, anvils, villagers...) ----------------

    private boolean isBlockedItem(ItemStack it) {
        return it != null && !it.getType().isAir() && f().materials(Feature.BLOCKED_ITEMS).contains(it.getType());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || bypass(p)) return;
        if (e.getView().getTopInventory().getHolder() instanceof Menu) return;
        if (f().materials(Feature.BLOCKED_ITEMS).isEmpty()) return;
        boolean blocked = isBlockedItem(e.getCurrentItem()) || isBlockedItem(e.getCursor());
        if (!blocked && e.getClick() == ClickType.NUMBER_KEY && e.getHotbarButton() >= 0) {
            blocked = isBlockedItem(p.getInventory().getItem(e.getHotbarButton()));
        }
        if (!blocked && e.getClick() == ClickType.SWAP_OFFHAND) {
            blocked = isBlockedItem(p.getInventory().getItemInOffHand());
        }
        if (blocked) {
            e.setCancelled(true);
            notice(p, "<red>That item is blocked.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || bypass(p)) return;
        if (isBlockedItem(e.getOldCursor())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSmith(PrepareSmithingEvent e) {
        ItemStack result = e.getResult();
        if (result == null || bypass(e.getView().getPlayer())) return;
        if (blockedResult(result.getType()) != null) e.setResult(null);
    }

    // ---------------- netherite usage ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakWithNetherite(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (f().on(Feature.NETHERITE_TOOLS) || bypass(p)) return;
        if (isNetheriteTool(p.getInventory().getItemInMainHand().getType())) {
            e.setCancelled(true);
            notice(p, "<red>Netherite tools are disabled.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHitWithNetherite(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || f().on(Feature.NETHERITE_TOOLS) || bypass(p)) return;
        if (isNetheriteTool(p.getInventory().getItemInMainHand().getType())) {
            e.setCancelled(true);
            notice(p, "<red>Netherite tools are disabled.");
        }
    }

    // ---------------- totems / pearls / blocked item usage ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent e) {
        if (e.getEntity() instanceof Player p && !f().on(Feature.TOTEMS) && !bypass(p)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        ItemStack item = e.getItem();
        if (item == null || !e.getAction().isRightClick()) return;
        Player p = e.getPlayer();
        if (bypass(p)) return;
        if (item.getType() == Material.ENDER_PEARL && !f().on(Feature.ENDER_PEARLS)) {
            e.setUseItemInHand(Event.Result.DENY);
            notice(p, "<red>Ender pearls are disabled.");
            return;
        }
        if (f().materials(Feature.BLOCKED_ITEMS).contains(item.getType())) {
            e.setUseItemInHand(Event.Result.DENY);
            notice(p, "<red>That item is blocked.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (bypass(e.getPlayer())) return;
        if (f().materials(Feature.BLOCKED_ITEMS).contains(e.getItemInHand().getType())) {
            e.setCancelled(true);
            notice(e.getPlayer(), "<red>That item is blocked.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p) || bypass(p)) return;
        Item itemEntity = e.getItem();
        ItemStack stack = itemEntity.getItemStack();
        Material type = stack.getType();
        if (f().materials(Feature.BLOCKED_ITEMS).contains(type)) {
            e.setCancelled(true);
            return;
        }
        Integer limit = f().itemLimits().get(type);
        if (limit == null) return;
        int allowed = limit - count(p.getInventory(), type);
        if (allowed >= stack.getAmount()) return;
        e.setCancelled(true);
        if (allowed > 0) {
            ItemStack give = stack.clone();
            give.setAmount(allowed);
            Map<Integer, ItemStack> left = p.getInventory().addItem(give);
            int given = allowed - left.values().stream().mapToInt(ItemStack::getAmount).sum();
            ItemStack rest = stack.clone();
            rest.setAmount(stack.getAmount() - given);
            itemEntity.setItemStack(rest);
        }
        notice(p, "<red>You can only carry " + limit + " " + Text.pretty(type.name()) + ".");
    }

    // ---------------- enchant blocker ----------------

    private boolean isBlocked(Enchantment ench) {
        return f().blockedEnchants().contains(ench.getKey());
    }

    /** Highest level allowed for this enchantment: 0 = blocked. */
    private int allowedLevel(Enchantment ench) {
        if (isBlocked(ench)) return 0;
        Integer limit = f().enchantLimits().get(ench.getKey());
        return limit == null ? Integer.MAX_VALUE : limit;
    }

    private boolean hasBlocked(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        for (Enchantment en : meta.getEnchants().keySet()) if (isBlocked(en)) return true;
        if (meta instanceof EnchantmentStorageMeta esm) {
            for (Enchantment en : esm.getStoredEnchants().keySet()) if (isBlocked(en)) return true;
        }
        return false;
    }

    /** Any enchant on the item that is blocked or above its level cap. */
    private boolean breaksRules(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        for (Map.Entry<Enchantment, Integer> e : meta.getEnchants().entrySet()) {
            if (e.getValue() > allowedLevel(e.getKey())) return true;
        }
        if (meta instanceof EnchantmentStorageMeta esm) {
            for (Map.Entry<Enchantment, Integer> e : esm.getStoredEnchants().entrySet()) {
                if (e.getValue() > allowedLevel(e.getKey())) return true;
            }
        }
        return false;
    }

    /** Removes blocked enchants and lowers capped ones to their limit. */
    private void strip(ItemStack item) {
        if (!breaksRules(item)) return;
        ItemMeta meta = item.getItemMeta();
        for (Map.Entry<Enchantment, Integer> e : new HashMap<>(meta.getEnchants()).entrySet()) {
            int allowed = allowedLevel(e.getKey());
            if (e.getValue() <= allowed) continue;
            meta.removeEnchant(e.getKey());
            if (allowed > 0) meta.addEnchant(e.getKey(), allowed, true);
        }
        if (meta instanceof EnchantmentStorageMeta esm) {
            for (Map.Entry<Enchantment, Integer> e : new HashMap<>(esm.getStoredEnchants()).entrySet()) {
                int allowed = allowedLevel(e.getKey());
                if (e.getValue() <= allowed) continue;
                esm.removeStoredEnchant(e.getKey());
                if (allowed > 0) esm.addStoredEnchant(e.getKey(), allowed, true);
            }
        }
        item.setItemMeta(meta);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent e) {
        if (f().blockedEnchants().isEmpty() && f().enchantLimits().isEmpty()) return;
        e.getEnchantsToAdd().keySet().removeIf(this::isBlocked);
        e.getEnchantsToAdd().replaceAll((ench, level) -> Math.min(level, allowedLevel(ench)));
        if (e.getEnchantsToAdd().isEmpty()) {
            e.setCancelled(true);
            notice(e.getEnchanter(), "<red>That enchantment is blocked.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent e) {
        if (bypass(e.getView().getPlayer())) return;
        ItemStack result = e.getResult();
        if (result == null) return;
        if (hasBlocked(result) || isBlockedItem(result)) {
            e.setResult(null);
        } else if (breaksRules(result)) {
            ItemStack capped = result.clone();
            strip(capped);
            e.setResult(capped);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLoot(LootGenerateEvent e) {
        if (f().blockedEnchants().isEmpty() && f().enchantLimits().isEmpty()) return;
        List<ItemStack> loot = new ArrayList<>(e.getLoot());
        for (ItemStack item : loot) strip(item);
        e.setLoot(loot);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getCaught() instanceof Item item && (!f().blockedEnchants().isEmpty() || !f().enchantLimits().isEmpty())) {
            ItemStack stack = item.getItemStack();
            strip(stack);
            item.setItemStack(stack);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTrade(VillagerAcquireTradeEvent e) {
        MerchantRecipe r = e.getRecipe();
        ItemStack result = r.getResult();
        if (hasBlocked(result)) {
            e.setCancelled(true);
        } else if (breaksRules(result)) {
            ItemStack capped = result.clone();
            strip(capped);
            MerchantRecipe copy = new MerchantRecipe(capped, r.getUses(), r.getMaxUses(), r.hasExperienceReward(),
                    r.getVillagerExperience(), r.getPriceMultiplier(), r.getDemand(), r.getSpecialPrice());
            copy.setIngredients(r.getIngredients());
            e.setRecipe(copy);
        }
    }

    // ---------------- potion blocker ----------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotion(EntityPotionEffectEvent e) {
        if (!(e.getEntity() instanceof Player p) || bypass(p)) return;
        PotionEffect effect = e.getNewEffect();
        if (effect == null || f().blockedPotions().isEmpty()) return;
        EntityPotionEffectEvent.Cause cause = e.getCause();
        if (cause != EntityPotionEffectEvent.Cause.POTION_DRINK && cause != EntityPotionEffectEvent.Cause.POTION_SPLASH
                && cause != EntityPotionEffectEvent.Cause.AREA_EFFECT_CLOUD && cause != EntityPotionEffectEvent.Cause.ARROW) return;
        Integer from = f().blockedPotions().get(effect.getType().getKey());
        if (from == null || effect.getAmplifier() + 1 < from) return;
        e.setCancelled(true);
        notice(p, from == 1 ? "<red>That potion effect is blocked."
                : "<red>Only level I of that potion effect is allowed.");
    }

    // ---------------- periodic enforcement ----------------

    private static int count(PlayerInventory inv, Material type) {
        int total = 0;
        for (ItemStack it : inv.getContents()) if (it != null && it.getType() == type) total += it.getAmount();
        return total;
    }

    private void enforce() {
        boolean armorOff = !f().on(Feature.NETHERITE_ARMOR);
        Map<Material, Integer> limits = f().itemLimits();
        if (!armorOff && limits.isEmpty()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission(SMPTools.PERM_BYPASS)) continue;
            PlayerInventory inv = p.getInventory();
            if (armorOff) {
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack worn = inv.getItem(slot);
                    if (worn != null && isNetheriteArmor(worn.getType())) {
                        inv.setItem(slot, null);
                        for (ItemStack left : inv.addItem(worn).values()) p.getWorld().dropItemNaturally(p.getLocation(), left);
                        notice(p, "<red>Netherite armor is disabled.");
                    }
                }
            }
            for (Map.Entry<Material, Integer> e : limits.entrySet()) {
                int excess = count(inv, e.getKey()) - e.getValue();
                if (excess <= 0) continue;
                ItemStack[] contents = inv.getContents();
                for (int i = contents.length - 1; i >= 0 && excess > 0; i--) {
                    ItemStack it = contents[i];
                    if (it == null || it.getType() != e.getKey()) continue;
                    int take = Math.min(excess, it.getAmount());
                    ItemStack drop = it.clone();
                    drop.setAmount(take);
                    it.setAmount(it.getAmount() - take);
                    inv.setItem(i, it.getAmount() <= 0 ? null : it);
                    p.getWorld().dropItemNaturally(p.getLocation(), drop);
                    excess -= take;
                }
                notice(p, "<red>You can only carry " + e.getValue() + " " + Text.pretty(e.getKey().name()) + ".");
            }
        }
    }
}
