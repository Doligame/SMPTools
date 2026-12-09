# SMPTools

A plugin for running a private SMP. Type `/smptools` and a menu opens with every rule on the server as an item. Green is on, red is off, and clicking switches it.

One jar works on Paper 1.21 through 26.3. I've tested it on 1.21, 1.21.11, 26.1.2, 26.2 and 26.3.

Questions, bugs or ideas: [Discord](https://discord.gg/dz3yzRx35q)

## Installing

1. Use Paper or a Paper fork like Purpur. Spigot and Folia are not supported.
2. Drop `SMPTools.jar` into `plugins/` and restart.
3. Run `/smptools` as an op.

You need Java 21 or newer for 1.21.x and Java 25 for 26.x. The server needs those versions anyway.

## Features

Everything below is a button in `/smptools`, and most of it can also be set in `config.yml`.

### Combat

- PvP on or off.
- PvP protection for new players, for as many minutes as you choose. They can end it early with `/smptools protection off`. You can also give players a short protection after they respawn.
- Combat log. If you log out in the middle of a fight, you die. You can also block commands like `/home` or `/spawn` while someone is in combat.
- Elytra and Riptide tridents can be turned off during combat, so nobody flies away from a fight. Elytra can also be turned off for the whole server.
- Cooldowns, in seconds, for ender pearls, enchanted golden apples, wind charges and mace hits.
- When the player you're fighting dies, combat ends for both of you.
- Separate switches for totems, ender pearls, end crystals, respawn anchor explosions and bed bombing.
- TNT insta kill. With it off, TNT can't do more than a damage cap you set.
- Attribute swap turns Paper's block on hotbar-swap tricks on or off. It only shows up on versions where Paper has that setting (1.21.11 and up).

### Lifesteal

- Kill a player and you take one of their hearts.
- At 0 hearts you get a permanent ban.
- `/withdrawheart [amount]` turns your hearts into Heart items you can give to someone. Right-click one to use it. Hearts can't be crafted into anything.
- `/smptools revive <player>` lifts the ban and gives some hearts back.
- Player head drop. Kill a player and their head drops, with your name on it. This one works without lifesteal too.

### Items

- Netherite armor and netherite tools can each be turned off.
- A mace limit sets how many maces the whole server can craft.
- Blocked items: put an item from your inventory on the list and nobody can use, place, craft or pick it up.
- The recipe blocker stops items from being crafted. Players who already have them can still use them.
- Enchant limits. Block an enchantment, or cap it at a lower level (say Protection III). This covers enchanting tables, anvils, loot, fishing and villager trades.
- Potion blocker. Turn off an effect completely, or only allow level I (so Strength I works but Strength II doesn't). It covers drinking, splash and lingering potions and tipped arrows. Beacons still work.
- Item limits cap how many of an item one player can carry, for example 2 totems. Anything over the limit gets dropped.
- Crafters, anvils and chests follow the same rules, so players can't use them to get around a block.

### World

- TNT griefing and mob griefing on or off.
- The Nether and The End on or off.
- Keep inventory.
- One player sleep.
- Phantoms on or off.
- World border. Set the size and center from the menu, and have it shrink or grow over time for events. The Nether gets a matching border at 1/8 the size.
- Hardcore. Players who die become spectators until an admin revives them.
- Anti stasis chamber deletes ender pearls held in bubble columns.
- String duper. On 1.21 and 1.21.1 the normal dupers work. Mojang patched them in 1.21.2, so from there SMPTools has its own: water flowing out of a waterlogged trapdoor into string attached to a tripwire hook drops 1 string each time.

### Chat

- Mute chat for everyone except admins with one click.

### Quality of life

- Sit on stairs, slabs and carpets by right-clicking them with an empty hand.
- Villager pickup. Sneak and right-click a villager with an empty hand and it goes into your inventory as a head. Place the head to get the same villager back with its trades.
- Insta restock keeps villager trades from running out.
- Tree miner. Cut one log with an axe and the tree comes down. Sneak to cut a single log.
- XP clumps make orbs get picked up all at once.
- Easier recipes: a golden apple from 4 gold, a cobweb from 5 string, and an anvil from 6 iron ingots and an iron block.
- A tab list and scoreboard, set up in `config.yml` with placeholders like `{ping}`, `{kills}` and `{hearts}`.

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/smptools` | Opens the menu | Everyone can look (you can turn that off in the menu), `smptools.admin` to change things |
| `/smptools reload` | Reloads `config.yml` | `smptools.admin` |
| `/smptools revive <player>` | Lifts a ban, revives a hardcore player and gives hearts back | `smptools.admin` |
| `/smptools protection [off]` | Shows or ends your own PvP protection | Everyone |
| `/warn <player> [reason]` | Warns a player. At 3 warnings a command runs (a ban by default) | `smptools.warn` |
| `/warns [player]` | Shows warnings | Everyone for their own, `smptools.warn` for others |
| `/clearwarns <player>` | Clears a player's warnings | `smptools.warn` |
| `/invsee <player> [ender]` | Opens a player's inventory or ender chest | `smptools.invsee` (`smptools.invsee.edit` to change it) |
| `/withdrawheart [amount]` | Turns your hearts into Heart items | Everyone, while lifesteal is on |

`smptools.bypass` skips item rules, dimension rules and the combat log punishment. Nobody has it by default, ops included.

## Paper settings

Attribute swap, and the string duper on 1.21 and 1.21.1, change settings that Paper lists under `unsupported-settings`. SMPTools only changes them in memory and never writes to `paper-global.yml`. The original values come back when the plugin shuts down.

## Building

```
mvn package
```

The jar ends up in `target/`.

## License

[MIT](LICENSE)
