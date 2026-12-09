package me.doli.smptools;

import me.doli.smptools.util.Compat;
import me.doli.smptools.util.PaperHook;
import org.bukkit.Material;

/**
 * Every setting that appears in the /smptools menu.
 * The config key is stored under "features.&lt;key&gt;" in config.yml.
 */
public enum Feature {

    STRING_DUPER("string-duper", "String Duper", Material.STRING, Type.TOGGLE, false, 0, 0,
            "String dupers drop string (works on every version)."),
    PLAYER_MENU_VIEW("players-can-view-menu", "Players Can View Menu", Material.SPYGLASS, Type.TOGGLE, true, 0, 0,
            "Non-admins can open this menu (view only)."),
    CHAT("chat", "Chat", Material.WRITABLE_BOOK, Type.TOGGLE, true, 0, 0,
            "Players can talk in chat. Admins always can."),
    ONE_PLAYER_SLEEP("one-player-sleep", "One Player Sleep", Material.CLOCK, Type.TOGGLE, false, 0, 0,
            "One sleeping player skips the night."),
    TNT_GRIEF("tnt-grief", "TNT Griefing", Material.TNT, Type.TOGGLE, true, 0, 0,
            "TNT explosions break blocks."),
    TNT_INSTA_KILL("tnt-insta-kill", "TNT Insta Kill", Material.TNT_MINECART, Type.TOGGLE, false, 0, 0,
            "When disabled, TNT damage to players is capped."),
    MOB_GRIEF("mob-grief", "Mob Griefing", Material.CREEPER_HEAD, Type.TOGGLE, true, 0, 0,
            "Creepers, endermen, withers etc. change blocks."),
    PHANTOMS("phantoms", "Phantoms", Material.PHANTOM_MEMBRANE, Type.TOGGLE, true, 0, 0,
            "Phantoms spawn at night."),
    PVP("pvp", "PvP", Material.IRON_SWORD, Type.TOGGLE, true, 0, 0,
            "Players can damage each other."),
    KEEP_INVENTORY("keep-inventory", "Keep Inventory", Material.CHEST, Type.TOGGLE, false, 0, 0,
            "Players keep items and XP on death."),
    TAB("tab", "Custom Tab", Material.PLAYER_HEAD, Type.TOGGLE, false, 0, 0,
            "Tab list header/footer (edit in config.yml)."),
    SCOREBOARD("scoreboard", "Scoreboard", Material.OAK_SIGN, Type.TOGGLE, false, 0, 0,
            "Sidebar scoreboard (edit in config.yml)."),
    NETHER("nether", "Nether", Material.NETHERRACK, Type.TOGGLE, true, 0, 0,
            "Players can enter the Nether."),
    END("end", "The End", Material.END_STONE, Type.TOGGLE, true, 0, 0,
            "Players can enter The End."),
    WORLD_BORDER("world-border", "World Border", Material.FILLED_MAP, Type.BORDER, false, 0, 0,
            "Set the world border size, center and shrink time."),
    NETHERITE_ARMOR("netherite-armor", "Netherite Armor", Material.NETHERITE_CHESTPLATE, Type.TOGGLE, true, 0, 0,
            "Netherite armor can be made and worn."),
    NETHERITE_TOOLS("netherite-tools", "Netherite Tools", Material.NETHERITE_SWORD, Type.TOGGLE, true, 0, 0,
            "Netherite tools/weapons can be made and used."),
    MACE_LIMIT("mace-limit", "Mace Crafting Limit", Material.MACE, Type.NUMBER, false, -1, -1,
            "How many maces can be crafted on the server."),
    TOTEMS("totems", "Totem Usage", Material.TOTEM_OF_UNDYING, Type.TOGGLE, true, 0, 0,
            "Totems of Undying work."),
    COMBAT_LOG("combat-log", "Combat Log", Material.REDSTONE_TORCH, Type.TOGGLE, false, 0, 0,
            "Logging out in combat kills you."),
    ELYTRA("elytra", "Elytra", Material.FIREWORK_ROCKET, Type.TOGGLE, true, 0, 0,
            "Players can glide with elytra."),
    ELYTRA_IN_COMBAT("elytra-in-combat", "Elytra In Combat", Material.ELYTRA, Type.TOGGLE, false, 0, 0,
            "Players can glide while in combat."),
    TRIDENT_IN_COMBAT("trident-in-combat", "Riptide In Combat", Material.TRIDENT, Type.TOGGLE, false, 0, 0,
            "Players can use riptide while in combat."),
    ENDER_PEARLS("ender-pearls", "Ender Pearls", Material.ENDER_PEARL, Type.TOGGLE, true, 0, 0,
            "Players can throw ender pearls."),
    PEARL_COOLDOWN("ender-pearl-cooldown", "Ender Pearl Cooldown", Material.ENDER_EYE, Type.NUMBER, false, 0, 0,
            "Seconds between ender pearl throws."),
    GAPPLE_COOLDOWN("enchanted-apple-cooldown", "Enchanted Apple Cooldown", Material.ENCHANTED_GOLDEN_APPLE, Type.NUMBER, false, 0, 0,
            "Seconds between eating enchanted golden apples."),
    WIND_CHARGE_COOLDOWN("wind-charge-cooldown", "Wind Charge Cooldown", Material.WIND_CHARGE, Type.NUMBER, false, 0, 0,
            "Seconds between wind charge throws."),
    MACE_COOLDOWN("mace-cooldown", "Mace Cooldown", Material.HEAVY_CORE, Type.NUMBER, false, 0, 0,
            "Seconds between hits with a mace."),
    BLOCKED_ITEMS("blocked-items", "Blocked Items", Material.BARRIER, Type.MATERIAL_LIST, false, 0, 0,
            "Items that can't be used, placed, crafted or picked up."),
    RECIPE_BLOCKER("blocked-recipes", "Recipe Blocker", Material.CRAFTING_TABLE, Type.MATERIAL_LIST, false, 0, 0,
            "Items that can't be crafted."),
    ENCHANT_BLOCKER("blocked-enchants", "Enchant Limits", Material.ENCHANTED_BOOK, Type.ENCHANT_LIST, false, 0, 0,
            "Block enchantments or cap their level."),
    POTION_BLOCKER("blocked-potions", "Potion Blocker", Material.BREWING_STAND, Type.POTION_MAP, false, 0, 0,
            "Potion effects that don't work, or only up to a level."),
    ITEM_LIMIT("item-limits", "Item Limit", Material.HOPPER, Type.LIMIT_MAP, false, 0, 0,
            "Max amount of an item a player can carry."),
    HARDCORE("hardcore", "Hardcore", Material.WITHER_SKELETON_SKULL, Type.TOGGLE, false, 0, 0,
            "Dead players become spectators."),
    SIT_STAIRS("sit-stairs", "Sit On Stairs", Material.OAK_STAIRS, Type.TOGGLE, false, 0, 0,
            "Right-click stairs with an empty hand to sit."),
    SIT_CARPETS("sit-carpets", "Sit On Carpets", Material.WHITE_CARPET, Type.TOGGLE, false, 0, 0,
            "Right-click carpets with an empty hand to sit."),
    SIT_SLABS("sit-slabs", "Sit On Slabs", Material.OAK_SLAB, Type.TOGGLE, false, 0, 0,
            "Right-click slabs with an empty hand to sit."),
    ATTRIBUTE_SWAP("attribute-swap", "Attribute Swap", Material.GOLDEN_AXE, Type.TOGGLE, true, 0, 0,
            "Classic attribute swapping (hotbar swap on hit)."),
    VILLAGER_PICKUP("villager-pickup", "Villager Pickup", Material.VILLAGER_SPAWN_EGG, Type.TOGGLE, false, 0, 0,
            "Sneak + right-click a villager to pick it up as a head."),
    LIFESTEAL("lifesteal", "Lifesteal", Material.NETHER_STAR, Type.TOGGLE, false, 0, 0,
            "Kill players to steal hearts. 0 hearts = banned."),
    HEAD_DROP("player-head-drop", "Player Head Drop", Material.ZOMBIE_HEAD, Type.TOGGLE, false, 0, 0,
            "Killing a player drops their head."),
    PVP_PROTECTION_ON("pvp-protection", "PvP Protection", Material.SHIELD, Type.TOGGLE, true, 0, 0,
            "New players can't fight other players for a while."),
    PVP_PROTECTION("pvp-protection-minutes", "PvP Protection Time", Material.RECOVERY_COMPASS, Type.NUMBER, false, 10, 1,
            "Minutes of PvP protection for new players."),
    INSTA_RESTOCK("insta-restock", "Insta Restock", Material.EMERALD, Type.TOGGLE, false, 0, 0,
            "Villager trades never run out."),
    EZ_GAPS("ez-gaps", "Easy Golden Apples", Material.GOLDEN_APPLE, Type.TOGGLE, false, 0, 0,
            "Golden apple from 4 gold ingots (+ shape)."),
    EZ_COBWEB("ez-cobweb", "Easy Cobwebs", Material.COBWEB, Type.TOGGLE, false, 0, 0,
            "Cobweb from 5 string (X shape)."),
    EZ_ANVIL("ez-anvil", "Easy Anvils", Material.ANVIL, Type.TOGGLE, false, 0, 0,
            "Anvil from 6 iron ingots + 1 iron block."),
    END_CRYSTALS("end-crystals", "End Crystals", Material.END_CRYSTAL, Type.TOGGLE, true, 0, 0,
            "End crystals can be placed (always allowed in The End)."),
    ANCHORS("respawn-anchors", "Anchor Explosions", Material.RESPAWN_ANCHOR, Type.TOGGLE, true, 0, 0,
            "Respawn anchors can explode outside the Nether."),
    BED_BOMBING("bed-bombing", "Bed Bombing", Material.RED_BED, Type.TOGGLE, true, 0, 0,
            "Beds can explode in the Nether and The End."),
    CLUMPS("xp-clumps", "XP Clumps", Material.EXPERIENCE_BOTTLE, Type.TOGGLE, false, 0, 0,
            "XP orbs are picked up instantly."),
    ANTI_STASIS("anti-stasis", "Anti Stasis Chamber", Material.SOUL_SAND, Type.TOGGLE, false, 0, 0,
            "Removes ender pearls held in stasis chambers."),
    TREE_MINER("tree-miner", "Tree Miner", Material.DIAMOND_AXE, Type.TOGGLE, false, 0, 0,
            "Break a log with an axe to cut the whole tree.");

    public enum Type { TOGGLE, NUMBER, MATERIAL_LIST, ENCHANT_LIST, LIMIT_MAP, POTION_MAP, BORDER }

    private final String key;
    private final String displayName;
    private final Material icon;
    private final Type type;
    private final boolean defaultToggle;
    private final int defaultNumber;
    private final int min;
    private final String description;

    Feature(String key, String displayName, Material icon, Type type, boolean defaultToggle,
            int defaultNumber, int min, String description) {
        this.key = key;
        this.displayName = displayName;
        this.icon = icon;
        this.type = type;
        this.defaultToggle = defaultToggle;
        this.defaultNumber = defaultNumber;
        this.min = min;
        this.description = description;
    }

    public String key() { return key; }
    public String path() { return "features." + key; }
    public String displayName() { return displayName; }
    public Material icon() { return icon; }
    public Type type() { return type; }
    public boolean defaultToggle() { return defaultToggle; }
    public int defaultNumber() { return defaultNumber; }
    public int min() { return min; }
    public String description() { return description; }

    /** Some features depend on server internals that only exist on certain versions. */
    public boolean isAvailable() {
        return switch (this) {
            case ATTRIBUTE_SWAP -> PaperHook.has(PaperHook.ATTRIBUTE_SWAP_FIELD);
            // Before 1.21.2 vanilla dupers work once Paper allows them; from 1.21.2 SMPTools runs its own.
            case STRING_DUPER -> !Compat.versionBefore(1, 21, 2) || PaperHook.hasAny(PaperHook.STRING_DUPE_FIELDS);
            default -> true;
        };
    }
}
