package me.doli.smptools.feature;

import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

/** Easy golden apple / cobweb / anvil recipes. */
public final class RecipeManager {

    private final SMPTools plugin;
    private final NamespacedKey gapple, cobweb, anvil;

    public RecipeManager(SMPTools plugin) {
        this.plugin = plugin;
        this.gapple = new NamespacedKey(plugin, "ez_golden_apple");
        this.cobweb = new NamespacedKey(plugin, "ez_cobweb");
        this.anvil = new NamespacedKey(plugin, "ez_anvil");
    }

    public void apply() {
        set(gapple, plugin.features().on(Feature.EZ_GAPS), () -> {
            ShapedRecipe r = new ShapedRecipe(gapple, new ItemStack(Material.GOLDEN_APPLE));
            r.shape(" G ", "GAG", " G ");
            r.setIngredient('G', Material.GOLD_INGOT);
            r.setIngredient('A', Material.APPLE);
            return r;
        });
        set(cobweb, plugin.features().on(Feature.EZ_COBWEB), () -> {
            ShapedRecipe r = new ShapedRecipe(cobweb, new ItemStack(Material.COBWEB));
            r.shape("S S", " S ", "S S");
            r.setIngredient('S', Material.STRING);
            return r;
        });
        set(anvil, plugin.features().on(Feature.EZ_ANVIL), () -> {
            ShapedRecipe r = new ShapedRecipe(anvil, new ItemStack(Material.ANVIL));
            r.shape("III", " B ", "III");
            r.setIngredient('I', Material.IRON_INGOT);
            r.setIngredient('B', Material.IRON_BLOCK);
            return r;
        });
    }

    private void set(NamespacedKey key, boolean enabled, java.util.function.Supplier<ShapedRecipe> recipe) {
        boolean exists = Bukkit.getRecipe(key) != null;
        if (enabled && !exists) Bukkit.addRecipe(recipe.get(), true);
        else if (!enabled && exists) Bukkit.removeRecipe(key, true);
    }

    public void removeAll() {
        for (NamespacedKey key : new NamespacedKey[]{gapple, cobweb, anvil}) {
            if (Bukkit.getRecipe(key) != null) Bukkit.removeRecipe(key, false);
        }
    }
}
