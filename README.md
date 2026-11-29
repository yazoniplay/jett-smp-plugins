# Jett SMP Plugins

Java plugins for **Minecraft Java 1.21.11 on Purpur**.

## SoulMace

Every player receives a permanent, owner-bound Soul Mace. Its durability and vanilla enchantments can be managed normally. PvP kills grant XP, increase permanent kill totals and build a temporary streak. Death resets only the streak; levels, points and purchased upgrades persist in `plugins/JettMace/players.yml`.

### Progression and upgrades

- XP per player kill and configurable XP thresholds.
- Mace levels increase its base damage bonus.
- Every level gained grants **1 upgrade point**.
- Upgrade points are permanent and saved between restarts.
- Four upgrade paths, each with a real gameplay effect:
  - **Soul Power** (max 10): +1.5% mace damage per rank.
  - **Soul Harvest** (max 10): +2 XP per player kill per rank.
  - **Soul Guard** (max 10): -1% incoming damage per rank while carrying your mace.
  - **Soul Momentum** (max 5): +0.5% mace damage per rank for every 5 kills in your current streak.
- Upgrade prices scale with rank: the next rank costs current rank + 1 points.
- The GUI shows current rank, effects, cost, available points and purchase feedback.
- Five permanent awakenings unlock at levels 10, 20, 30, 40 and 50, each with a distinct name and combat particle identity.
- Five relics are discovered at those same milestones and tracked in the Relic Archive.
- Progression is capped at **level 100**. The XP curve starts at 50 and rises by 8 per level, keeping the climb challenging without an extreme grind.
- Level milestone rewards grant bonus Jett Coins at levels 10, 25, 50, 75 and 100.
- Kill streak rewards trigger at 3, 5, 10, 15, 20, 30, 50, 75 and 100 consecutive player kills, with larger payouts for high streaks.
- **Prestige (up to 10):** reach level 100, then use `/prestige` or the Prestige menu. Prestige resets level, XP and streak, but keeps lifetime kills, coins, enchants and purchased upgrades. Each prestige grants 5 upgrade points, 500 Jett Coins and +1.5% permanent mace damage by default. Prestige V unlocks the **Abyss Walker** title and 1,000 bonus coins; Prestige X unlocks **Sovereign Reaper** and 2,500 bonus coins.
- **Daily reward:** `/daily` grants 100 Jett Coins once per UTC day. Daily and weekly PvP trials remain additional gameplay objectives.
- Endgame progression continues through Prestige X, with a permanent damage bonus for every prestige rank.

### Blue GUI

`/soulmace` opens the main menu:
- Your Mace: level, kills, XP, streak and damage bonus.
- Progression: level milestones.
- Upgrade Workshop: purchase and manage permanent upgrades.
- Abilities: inspect active effects.
- Milestones: kill achievements.
- Leaderboard: top players by permanent kills.
- Settings: saved notification and level-up sound toggles.
- Admin Panel: operator-only config reload and plugin information.
- Soul Trials: daily and weekly PvP objectives with automatic Jett Coins and XP rewards.
- Relic Archive: view all five progression relics and their unlock requirements.

### Commands

| Command | Description | Permission |
|---|---|---|
| `/shop` | Open the marketplace with food, miscellaneous, mace, blocks, combat, tools and Soul Enchant categories. | Everyone |
| `/soulmace` | Open the Soul Mace GUI. | Everyone |
| `/smace` | Alias for `/soulmace`. | Everyone |
| `/mace` | Alias for `/soulmace`. | Everyone |
| `/soulmace reload` | Reload the plugin configuration. | `jettmace.admin` (operator by default) |
| `/soulmace test` | Show testing commands. | `jettmace.test` (operator by default) |
| `/soulmace test give <player>` | Give an online player their own owner-bound Soul Mace if they do not already have one. | `jettmace.test` |
| `/soulmace test mannequin` | Spawn a 100-HP test mannequin. Defeating it counts as a Soul Mace test kill and awards normal kill XP/progression. It respawns after 2 seconds. | `jettmace.test` |
| `/soulmace test remove` | Remove all Soul Mace test mannequins in your current world. | `jettmace.test` |

Admin economy, level, streak and reset commands can be run from console or in-game by operators. Their target must be online. The testing commands are operator-only by default.

## Build

Requirements: JDK 21 and Gradle 8.10 or newer.

```bash
gradle :soulmace:build
```

The JAR is created at `soulmace/build/libs/soulmace-1.0.0.jar`. Put it in the server's `plugins` directory and restart the server.

The GitHub Actions workflow builds from `main` and uploads the JAR as the **JettMace** artifact.


## Live HUD and custom enchantments

### Scoreboard and tablist
- Animated, live-updating sidebar with player, rank, level, kills, XP, streak and Soul Essence placeholders.
- Custom tablist header/footer and coloured player names.
- Both systems can be independently disabled and their text/layout edited in `config.yml` under `hud.scoreboard` and `hud.tablist`.
- Supported placeholders: `%player%`, `%rank%`, `%rank_color%`, `%level%`, `%prestige%`, `%kills%`, `%xp%`, `%xp_required%`, `%streak%`, `%coins%`, `%bounty%`, and `%essence%`.

### Soul Trials, awakenings and relics
- Daily trial: a rotating target of 3-5 player kills, rewarding 18 Soul Essence and 25 XP by default.
- Weekly trial: 15 player kills, rewarding 65 Soul Essence and 90 XP by default.
- Trial resets use UTC. Rewards are granted once when an objective is completed; no login streak or missed-day penalty is used. Test mannequins do not count toward PvP trials.
- Trial targets and rewards are configurable under `trials` in `config.yml`.
- Awakening tiers: Dormant, Azure, Astral, Eclipse, Celestial and Sovereign. The five awakened tiers begin at levels 10, 20, 30, 40 and 50.
- Relics: Azure Heart, Astral Compass, Eclipse Sigil, Celestial Core and Sovereign Crown.
- The scoreboard and tablist support `%xp_bar%`, `%awakening%`, `%relics%`, `%daily_trial%` and `%weekly_trial%` in addition to the existing placeholders.

### Soul Enchant Shop
- Every legitimate player kill awards **3 Jett Coins** (plus any trial or streak milestone rewards). Existing kills and progression are preserved.
- Open through `/shop` → Soul Enchant Shop, or directly with `/soulmace enchants`.
- **Rift Edge I-III:** +2.5% mace damage per rank.
- **Soulfire I-III:** chance to ignite a target on a mace hit.
- **Echo Burst I-III:** chance to trigger a sonic burst with bonus damage, on a short cooldown.
- Enchant ranks and Soul Essence are saved in the existing `players.yml`.


### Jett SMP Marketplace
- `/shop` opens the central marketplace with dedicated category menus.
- Categories: Food, Miscellaneous, Mace Supplies, Blocks, Combat, Tools and Soul Enchants.
- Purchases use Jett Coins, awarded for player kills, streaks, trials and daily rewards.
- Each listing shows its quantity and price; purchases validate available inventory space and balance before charging.
- `/soulmace shop` is also an alias for the marketplace; `/soulmace enchants` opens the enchant forge directly.
