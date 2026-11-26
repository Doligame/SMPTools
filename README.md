# SMPTools

The one plugin a private SMP needs. Type `/smptools`, a menu opens, and every rule on the server is an item you click. Green means on, red means off.

Works on **Paper 1.21 through 26.3** with one jar. Tested on 1.21, 1.21.11, 26.1.2, 26.2 and 26.3.

Questions, bugs or ideas: [Discord](https://discord.gg/dz3yzRx35q)

## Installing

1. Use Paper, or a fork of it like Purpur. Spigot and Folia are not supported.
2. Drop `SMPTools.jar` into `plugins/` and restart.
3. Run `/smptools` as an op.

Java 21 or newer for 1.21.x, Java 25 for 26.x (that's what the server itself needs anyway).

## Features

Everything below is a button in `/smptools`. Most of it can also be set in `config.yml`.

### Combat
- **PvP** on or off.
- **PvP Protection** for new players, with a set number of minutes. They can end it early with `/smptools protection off`. Can also give a short protection after respawning.
- **Combat Log.** Logging out in the middle of a fight kills you. You can also block commands like `/home` or `/spawn` during combat.
- **Elytra in combat** and **Riptide in combat** can be turned off, so nobody flies away from a fight.
- When the player you're fighting dies, combat ends for both of you.
- **Totems**, **Ender Pearls**, **End Crystals**, **Anchor explosions** and **Bed bombing** can each be turned off.
- **TNT insta kill.** When it's off, TNT can only do a set amount of damage.
- **Attribute Swap.** Turns Paper's block on hotbar-swap tricks on or off. Only shows on versions where Paper has that setting (1.21.11 and up).

### Lifesteal
- Kill a player, take one of their hearts.
- Hit 0 hearts and you get a permanent ban.
- `/withdrawheart [amount]` turns your hearts into Heart items you can give to someone. Right-click one to use it. Hearts can't be crafted into anything.
- `/smptools revive <player>` lifts the ban and gives some hearts back.

### Items
- **Netherite armor** and **Netherite tools** on or off.
- **Mace crafting limit.** Set how many maces the whole server can make.
- **Blocked Items.** Add an item from your inventory to the list, and nobody can use, place, craft or pick it up.
- **Recipe Blocker.** Items that can't be crafted.
- **Enchant Blocker.** Pick enchantments that can't be obtained from enchanting tables, anvils, loot, fishing or villagers.
- **Item Limit.** The most of an item one player can carry, for example 2 totems.
- These rules also cover crafters, anvils and chests, so there's no way around them.

### World
- **TNT griefing** and **Mob griefing** on or off.
- **Nether** and **The End** on or off.
- **One player sleep.**
- **Hardcore.** Players who die become spectators until an admin revives them.
- **Anti stasis chamber.** Deletes ender pearls held in bubble columns.
- **String Duper.** Only on 1.21 and 1.21.1. Mojang patched string dupers in 1.21.2.

### Quality of life
- **Sit** on stairs, slabs and carpets by right-clicking them with an empty hand.
- **Villager Pickup.** Sneak and right-click a villager with an empty hand and it turns into a head in your inventory. Place the head and you get the same villager back, trades and all.
- **Insta Restock.** Villager trades never run out.
- **Tree Miner.** Cut one log with an axe and the tree comes down. Sneak to cut a single log.
- **XP Clumps.** Orbs get picked up all at once.
- **Easy recipes:** golden apple from 4 gold, cobweb from 5 string, anvil from 6 iron ingots and an iron block.
- **Tab list** and **scoreboard**, set up in `config.yml` with placeholders like `{ping}`, `{kills}` and `{hearts}`.

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/smptools` | Opens the menu | everyone can look (turn that off in the menu), `smptools.admin` to change things |
| `/smptools reload` | Reloads `config.yml` | `smptools.admin` |
| `/smptools revive <player>` | Lifts a ban, revives a hardcore player and gives hearts back | `smptools.admin` |
| `/smptools protection [off]` | Shows or ends your own PvP protection | everyone |
| `/warn <player> [reason]` | Warns a player. At 3 warnings a command runs (a ban by default) | `smptools.warn` |
| `/warns [player]` | Shows warnings | everyone for themselves, `smptools.warn` for others |
| `/clearwarns <player>` | Clears a player's warnings | `smptools.warn` |
| `/invsee <player> [ender]` | Opens a player's inventory or ender chest | `smptools.invsee` (`smptools.invsee.edit` to change it) |
| `/withdrawheart [amount]` | Turns your hearts into Heart items | everyone, only while lifesteal is on |

`smptools.bypass` skips item rules, dimension rules and combat-log punishment. Nobody has it by default, not even ops.

## A note on Paper settings

Attribute Swap and String Duper work by changing settings Paper lists under `unsupported-settings`. The change only lives in memory. `paper-global.yml` is never touched, and the original values come back when the plugin shuts down.

## Building

```
mvn package
```

The jar ends up in `target/`.

## License

[MIT](LICENSE)
