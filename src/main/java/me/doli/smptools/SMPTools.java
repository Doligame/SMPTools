package me.doli.smptools;

import me.doli.smptools.command.InvseeCommand;
import me.doli.smptools.command.SMPToolsCommand;
import me.doli.smptools.command.WarnCommand;
import me.doli.smptools.feature.CombatManager;
import me.doli.smptools.feature.ItemRulesListener;
import me.doli.smptools.feature.LifestealManager;
import me.doli.smptools.feature.MiscListener;
import me.doli.smptools.feature.PlayerRulesListener;
import me.doli.smptools.feature.RecipeManager;
import me.doli.smptools.feature.ScoreboardManager;
import me.doli.smptools.feature.SitManager;
import me.doli.smptools.feature.TabManager;
import me.doli.smptools.feature.VillagerListener;
import me.doli.smptools.feature.WorldRulesListener;
import me.doli.smptools.gui.Menu;
import me.doli.smptools.gui.MenuListener;
import me.doli.smptools.util.PaperHook;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

public final class SMPTools extends JavaPlugin {

    public static final String PERM_ADMIN = "smptools.admin";
    public static final String PERM_BYPASS = "smptools.bypass";
    public static final String DISCORD = "https://discord.gg/dz3yzRx35q";

    /** Clickable Discord line for chat. */
    public void sendDiscord(CommandSender to) {
        to.sendMessage(Text.c("<gray>Support & updates: <click:open_url:'" + DISCORD + "'><hover:show_text:'<gray>Click to open'><#5865F2><u>" + DISCORD + "</u></hover></click>"));
    }

    private FeatureManager features;
    private DataStore data;
    private CombatManager combat;
    private RecipeManager recipes;
    private TabManager tab;
    private ScoreboardManager scoreboard;
    private SitManager sit;
    private LifestealManager lifesteal;
    private final Map<String, Boolean> paperOriginals = new HashMap<>();
    /** False while onEnable applies the saved settings, so toggles don't broadcast at startup. */
    private boolean started;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // Add options from newer versions to an existing config.yml without touching the user's values.
        getConfig().options().copyDefaults(true);
        saveConfig();
        data = new DataStore(this);
        features = new FeatureManager(this);
        combat = new CombatManager(this);
        recipes = new RecipeManager(this);
        tab = new TabManager(this);
        scoreboard = new ScoreboardManager(this);
        sit = new SitManager(this);

        register(new MenuListener());
        register(combat);
        register(sit);
        register(new WorldRulesListener(this));
        register(new ItemRulesListener(this));
        register(new PlayerRulesListener(this));
        register(new VillagerListener(this));
        lifesteal = new LifestealManager(this);
        register(lifesteal);
        command("withdrawheart", lifesteal);
        register(new MiscListener(this));
        register(new me.doli.smptools.feature.CooldownListener(this));
        register(scoreboard);

        command("smptools", new SMPToolsCommand(this));
        WarnCommand warn = new WarnCommand(this);
        command("warn", warn);
        command("warns", warn);
        command("clearwarns", warn);
        InvseeCommand invsee = new InvseeCommand(this);
        command("invsee", invsee);
        register(invsee);

        java.util.List<String> paperFields = new java.util.ArrayList<>(java.util.List.of(PaperHook.STRING_DUPE_FIELDS));
        paperFields.add(PaperHook.ATTRIBUTE_SWAP_FIELD);
        for (String field : paperFields) {
            Boolean value = PaperHook.get(field);
            if (value != null) paperOriginals.put(field, value);
        }

        applyAll();
        started = true;
        combat.start();
        tab.start();
        scoreboard.start();
        sit.start();
        Bukkit.getScheduler().runTaskTimer(this, data::save, 20L * 60, 20L * 60);
        getLogger().info("SMPTools enabled");
    }

    @Override
    public void onDisable() {
        if (sit != null) sit.removeAll();
        if (combat != null) combat.saveAll();
        if (recipes != null) recipes.removeAll();
        paperOriginals.forEach(PaperHook::set);
        if (data != null) data.save();
    }

    private void register(org.bukkit.event.Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    private void command(String name, TabExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) return;
        cmd.setExecutor(executor);
        cmd.setTabCompleter(executor);
    }

    public void reload() {
        reloadConfig();
        features.load();
        started = false;
        applyAll();
        started = true;
        refreshMenus();
    }

    private void applyAll() {
        for (Feature f : Feature.values()) applyFeature(f);
    }

    /** Called whenever a feature changes, to apply side effects that aren't checked on events. */
    public void applyFeature(Feature f) {
        switch (f) {
            case EZ_GAPS, EZ_COBWEB, EZ_ANVIL -> recipes.apply();
            case ATTRIBUTE_SWAP -> {
                // Paper's setting is "update equipment on player actions": true BLOCKS attribute swapping.
                if (f.isAvailable() && !PaperHook.set(PaperHook.ATTRIBUTE_SWAP_FIELD, !features.on(f))) {
                    getLogger().warning("Could not change Paper's attribute swap setting.");
                }
            }
            case STRING_DUPER -> {
                // Only 1.21 - 1.21.1 use Paper's setting; newer versions use WorldRulesListener#onStringDupe.
                if (me.doli.smptools.util.Compat.versionBefore(1, 21, 2)
                        && !PaperHook.setAll(features.on(f), PaperHook.STRING_DUPE_FIELDS)) {
                    getLogger().warning("Could not change Paper's string dupe setting.");
                }
            }
            case TAB -> tab.refresh();
            case CHAT -> {
                if (started) broadcast(features.on(f) ? "<green>Chat is open again." : "<red>Chat has been muted.");
            }
            case LIFESTEAL -> Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
            case SCOREBOARD -> scoreboard.refresh();
            default -> {
            }
        }
    }

    public void refreshMenus() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu menu) menu.render();
        }
    }

    public void msg(CommandSender to, String miniMessage) {
        to.sendMessage(Text.c(getConfig().getString("prefix", "") + miniMessage));
    }

    public void broadcast(String miniMessage) {
        Bukkit.broadcast(Text.c(getConfig().getString("prefix", "") + miniMessage));
    }

    public FeatureManager features() { return features; }
    public DataStore data() { return data; }
    public CombatManager combat() { return combat; }
    public LifestealManager lifesteal() { return lifesteal; }
}
