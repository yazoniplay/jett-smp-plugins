package dev.yazoniii.jettmace;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * Inventory-based interface for every player-facing Soul Mace feature.
 * All menus use one holder type so clicks are safely isolated from player inventories.
 */
public final class MaceMenuManager implements Listener {
    private static final String PREFIX = "&8[&b&lSOUL MACE&8] ";
    private final JettMacePlugin plugin;
    private final MaceManager maces;
    private final SoulEnchantManager enchants;

    public MaceMenuManager(JettMacePlugin plugin, MaceManager maces, SoulEnchantManager enchants) {
        this.plugin = plugin;
        this.maces = maces;
        this.enchants = enchants;
    }

    public void openMain(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bMain Menu");
        fillFrame(inv);
        inv.setItem(4, item(Material.MACE, "&b&lSOUL MACE", "&7Your weapon. Your progression.", "&8Jett SMP"));
        inv.setItem(10, item(Material.MACE, "&b&lYour Mace", "&7View level, XP, kills and bonuses.", "&eClick to open"));
        inv.setItem(12, item(Material.ENCHANTED_BOOK, "&3&lProgression", "&7Explore level milestones and perks.", "&eClick to open"));
        inv.setItem(14, item(Material.NETHER_STAR, "&b&lMilestones", "&7Track your permanent achievements.", "&eClick to open"));
        inv.setItem(16, item(Material.PLAYER_HEAD, "&9&lLeaderboard", "&7See the top mace hunters.", "&eClick to open"));
        inv.setItem(20, item(Material.BLAZE_POWDER, "&3&lAbilities", "&7View your active mace traits.", "&eClick to open"));
        inv.setItem(22, item(Material.SMITHING_TABLE, "&b&lUpgrade Workshop", "&7Spend upgrade points on permanent perks.", "&eClick to open"));
        inv.setItem(24, item(Material.ENCHANTED_BOOK, "&d&lSoul Enchant Shop", "&7Buy custom mace enchantments.", "&7Balance: &d" + maces.getEssence(player.getUniqueId()) + " Soul Essence", "&eClick to browse"));
        inv.setItem(28, item(Material.CLOCK, "&b&lSoul Trials", "&7Daily and weekly objectives.", "&7Earn Essence and XP through play.", "&eClick to view"));
        inv.setItem(30, item(Material.AMETHYST_SHARD, "&d&lRelic Archive", "&7Collect five awakening relics.", "&7Discovered: &d" + maces.getRelicCount(player.getUniqueId()) + "&8/&d5", "&eClick to explore"));
        inv.setItem(31, item(Material.COMPARATOR, "&3&lSettings", "&7Personalise notifications and sounds.", "&eClick to open"));
        inv.setItem(32, item(Material.NETHER_STAR, "&d&lPrestige", "&7Reach level 100 to ascend.", "&7Current prestige: &d" + maces.getPrestige(player.getUniqueId()), "&eClick to view"));
        if (player.hasPermission("jettmace.admin")) {
            inv.setItem(40, item(Material.COMMAND_BLOCK, "&c&lAdmin Panel", "&7Plugin controls and diagnostics.", "&eClick to open"));
        }
        openAnimated(player, inv);
    }

    public void openMace(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bYour Mace");
        fillFrame(inv);
        int level = maces.getLevel(player.getUniqueId());
        int xp = maces.getXp(player.getUniqueId());
        int needed = maces.getXpRequired(level);
        double bonus = maces.getDamageBonus(player.getUniqueId());
        inv.setItem(4, item(Material.MACE, "&b&lSOUL MACE &8• &fLevel " + level,
            "&7Bound permanently to you.", "&7Awakening: &b" + maces.getAwakeningName(player.getUniqueId()),
            "&7Relics discovered: &d" + maces.getRelicCount(player.getUniqueId()) + "&8/&d5",
            "&7Owner-locked"));
        inv.setItem(11, item(Material.PLAYER_HEAD, "&bKills", "&f" + maces.getKills(player.getUniqueId()),
            "&7Every player kill adds progression."));
        inv.setItem(13, item(Material.EXPERIENCE_BOTTLE, "&bExperience", "&f" + xp + " &8/ &f" + needed + " XP",
            progressBar(xp, needed), "&7Next level: &b" + Math.max(0, needed - xp) + " XP"));
        inv.setItem(15, item(Material.IRON_SWORD, "&bDamage Bonus", "&f+" + format(bonus) + "%",
            "&7Applied while holding your Soul Mace."));
        inv.setItem(22, item(Material.BLAZE_POWDER, "&bCurrent Kill Streak", "&f" + maces.getStreak(player.getUniqueId()),
            "&7Resets when you die."));
        inv.setItem(24, item(Material.NETHER_STAR, "&dPrestige Rank", "&f" + maces.getPrestige(player.getUniqueId()),
            "&7Permanent bonus: &a+" + format(maces.getPrestige(player.getUniqueId()) * 1.5) + "% damage"));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openProgression(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bProgression");
        fillFrame(inv);
        int level = maces.getLevel(player.getUniqueId());
        inv.setItem(4, item(Material.ENCHANTED_BOOK, "&b&lPROGRESSION TREE",
            "&7Track the level milestones on your path.", "&7Current level: &b" + level));
        int[] levels = {2, 5, 10, 15, 20, 30, 40, 50, 75, 100};
        Material[] icons = {Material.IRON_SWORD, Material.SHIELD, Material.FEATHER,
            Material.DIAMOND, Material.NETHER_STAR, Material.BEACON, Material.DRAGON_BREATH, Material.NETHER_STAR, Material.END_CRYSTAL, Material.DRAGON_EGG};
        String[] names = {"Sharpened Core", "Soul Guard", "Azure Awakening", "Deep Reserves",
            "Astral Awakening", "Eclipse Awakening", "Celestial Awakening", "Sovereign Awakening", "Abyssal Trial", "Prestige Awakened"};
        int[] milestoneSlots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21};
        for (int i = 0; i < levels.length; i++) {
            boolean unlocked = level >= levels[i];
            inv.setItem(milestoneSlots[i], item(unlocked ? icons[i] : Material.GRAY_DYE,
                (unlocked ? "&b&l" : "&8") + names[i],
                "&7Unlocks at level &b" + levels[i],
                unlocked ? "&aUNLOCKED" : "&cLOCKED",
                "&8Level milestone"));
        }
        inv.setItem(31, item(Material.EXPERIENCE_BOTTLE, "&bLevel Progress",
            "&7Current level: &f" + level,
            "&7XP: &b" + maces.getXp(player.getUniqueId()) + "&7/&b" + maces.getXpRequired(level),
            "&7Current awakening: &d" + maces.getAwakeningName(player.getUniqueId())));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openMilestones(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bMilestones");
        fillFrame(inv);
        int kills = maces.getKills(player.getUniqueId());
        int[] targets = {1, 10, 25, 50, 100, 250, 500, 1000};
        String[] names = {"First Blood", "Getting Started", "Rising Hunter", "Veteran",
            "Centurion", "Elite Hunter", "Legend", "Mythic"};
        for (int i = 0; i < targets.length; i++) {
            boolean done = kills >= targets[i];
            inv.setItem(10 + i, item(done ? Material.LIME_DYE : Material.GRAY_DYE,
                (done ? "&a&l" : "&7") + names[i],
                "&7Reach &b" + targets[i] + " &7player kills.",
                done ? "&aCOMPLETED" : "&c" + kills + " / " + targets[i]));
        }
        inv.setItem(31, item(Material.NETHER_STAR, "&bMilestone Summary",
            "&7Completed: &f" + countCompleted(kills, targets) + "&8/&f" + targets.length,
            "&7Total kills: &b" + kills));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openTrials(Player player) {
        UUID id = player.getUniqueId();
        int dailyTarget = maces.getDailyTrialTarget();
        int dailyProgress = maces.getDailyTrialProgress(id);
        int weeklyTarget = maces.getWeeklyTrialTarget();
        int weeklyProgress = maces.getWeeklyTrialProgress(id);
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bSoul Trials");
        fillFrame(inv);
        inv.setItem(4, item(Material.CLOCK, "&b&lSOUL TRIALS",
            "&7Fresh objectives rotate automatically.",
            "&7Progress is saved across restarts.",
            "&8Daily reset: 00:00 UTC"));
        boolean dailyDone = maces.isDailyTrialComplete(id);
        inv.setItem(20, item(dailyDone ? Material.LIME_DYE : Material.EXPERIENCE_BOTTLE,
            "&b&lDaily Trial: " + maces.getDailyTrialName(),
            "&7Earn &b" + dailyTarget + " &7player kills today.",
            progressBar(dailyProgress, dailyTarget),
            "&7Progress: &f" + dailyProgress + "&8/&f" + dailyTarget,
            dailyDone ? "&aREWARD CLAIMED" : "&7Reward: &d" + maces.getDailyTrialEssenceReward() + " Essence &8+ &b" + maces.getDailyTrialXpReward() + " XP"));
        boolean weeklyDone = maces.isWeeklyTrialComplete(id);
        inv.setItem(24, item(weeklyDone ? Material.LIME_DYE : Material.NETHER_STAR,
            "&d&lWeekly Trial: Soul Ascendant",
            "&7Earn &b" + weeklyTarget + " &7player kills this week.",
            progressBar(weeklyProgress, weeklyTarget),
            "&7Progress: &f" + weeklyProgress + "&8/&f" + weeklyTarget,
            weeklyDone ? "&aREWARD CLAIMED" : "&7Reward: &d" + maces.getWeeklyTrialEssenceReward() + " Essence &8+ &b" + maces.getWeeklyTrialXpReward() + " XP"));
        inv.setItem(31, item(Material.AMETHYST_SHARD, "&dSoul Essence",
            "&7Current balance: &d" + maces.getEssence(id),
            "&7Complete objectives through normal PvP.",
            "&8No streak loss or daily login requirement."));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openPrestige(Player player) {
        UUID id = player.getUniqueId();
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &dPrestige");
        fillFrame(inv);
        int level = maces.getLevel(id);
        int prestige = maces.getPrestige(id);
        inv.setItem(4, item(Material.NETHER_STAR, "&d&lPRESTIGE ASCENSION",
            "&7Reach level &b100 &7to ascend.",
            "&7Current level: &b" + level + "&8/&b100",
            "&7Prestige: &d" + prestige + "&8/&d10",
            "&7Permanent bonus: &a+" + format(prestige * 1.5) + "% damage"));
        inv.setItem(20, item(Material.EXPERIENCE_BOTTLE, "&bLevel 100 Required",
            level >= 100 ? "&aRequirement complete" : "&c" + level + "/100 levels",
            "&7Your level and XP reset to 1 and 0."));
        inv.setItem(22, item(Material.NETHER_STAR, "&d&lASCEND",
            "&7Prestige reward:", "&e+5 Upgrade Points", "&6+500 Jett Coins",
            "&a+1.5% permanent mace damage",
            "&7Keeps kills, coins, enchants and upgrades.",
            level >= 100 && prestige < 10 ? "&eClick to prestige" : "&cNot available"));
        inv.setItem(24, item(Material.BOOK, "&bEndgame",
            "&7Prestige up to 10 times.",
            "&7Each rank increases permanent damage.",
            "&7Reach Prestige X to master the mace."));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openRelics(Player player) {
        UUID id = player.getUniqueId();
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &dRelic Archive");
        fillFrame(inv);
        String[] names = {"Azure Heart", "Astral Compass", "Eclipse Sigil", "Celestial Core", "Sovereign Crown"};
        String[] descriptions = {
            "The first spark of the awakened mace.",
            "A relic attuned to distant stars.",
            "A mark forged in the eclipse.",
            "A core carrying celestial energy.",
            "The final symbol of mastery."
        };
        int[] levels = {10, 20, 30, 40, 50};
        int[] slots = {10, 12, 14, 16, 22};
        for (int i = 0; i < names.length; i++) {
            boolean unlocked = maces.hasRelic(id, i);
            inv.setItem(slots[i], item(unlocked ? Material.AMETHYST_SHARD : Material.GRAY_DYE,
                (unlocked ? "&d&l" : "&8") + names[i],
                "&7" + descriptions[i],
                "&7Unlock at Soul Mace level &b" + levels[i],
                unlocked ? "&aDISCOVERED" : "&cUNDISCOVERED"));
        }
        inv.setItem(31, item(Material.NETHER_STAR, "&d&lRELIC COLLECTION",
            "&7Discovered: &d" + maces.getRelicCount(id) + "&8/&d5",
            "&7Current awakening: &b" + maces.getAwakeningName(id),
            "&8Each relic marks a permanent milestone."));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openLeaderboard(Player player) {
        Inventory inv = menu(player, 54, "&0Soul Mace &8| &bLeaderboard");
        fillFrame(inv);
        inv.setItem(4, item(Material.GOLDEN_HELMET, "&b&lTOP MACE HUNTERS", "&7Ranked by permanent player kills."));
        List<UUID> players = maces.getLeaderboard();
        int[] rankSlots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21};
        int rank = 1;
        for (UUID id : players) {
            if (rank > rankSlots.length) break;
            OfflinePlayer target = Bukkit.getOfflinePlayer(id);
            int kills = maces.getKills(id);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                String rankColor = rank == 1 ? "&6&l" : rank == 2 ? "&f&l" : rank == 3 ? "&c&l" : "&b";
                meta.setDisplayName(color(rankColor + "#" + rank + " &f&l" + safeName(target)));
                meta.setLore(List.of(color("&7Permanent player kills: &c&l" + kills),
                    color("&7Soul Mace level: &b" + maces.getLevel(id)),
                    color("&8Ranked by lifetime kills")));
                head.setItemMeta(meta);
            }
            inv.setItem(rankSlots[rank - 1], head);
            rank++;
        }
        if (rank == 1) inv.setItem(22, item(Material.PAPER, "&7No rankings yet", "&7Player kills will appear here."));
        inv.setItem(49, backItem());
        openAnimated(player, inv);
    }

    public void openAbilities(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bAbilities");
        fillFrame(inv);
        int level = maces.getLevel(player.getUniqueId());
        inv.setItem(11, item(Material.IRON_SWORD, "&b&lSoul Force",
            "&7Permanent damage scaling while holding your Soul Mace.",
            "&7Current bonus: &a+" + format(maces.getDamageBonus(player.getUniqueId())) + "%",
            "&7Scales with every mace level."));
        inv.setItem(13, item(Material.EXPERIENCE_BOTTLE, "&b&lSoul Harvest",
            "&7Upgrade rank: &f" + maces.getUpgradeLevel(player.getUniqueId(), "harvest"),
            "&7Bonus: &b+" + (maces.getUpgradeLevel(player.getUniqueId(), "harvest") * 2) + " XP &7per kill."));
        inv.setItem(15, item(Material.SHIELD, "&b&lSoul Guard",
            "&7Upgrade rank: &f" + maces.getUpgradeLevel(player.getUniqueId(), "guard"),
            "&7Damage reduction: &b" + maces.getUpgradeLevel(player.getUniqueId(), "guard") + "%"));
        inv.setItem(20, item(Material.FEATHER, "&b&lSoul Momentum",
            "&7Upgrade rank: &f" + maces.getUpgradeLevel(player.getUniqueId(), "momentum"),
            "&7Bonus damage grows every 5 kills in your streak."));
        inv.setItem(22, item(Material.BEDROCK, "&b&lOwner's Bond",
            "&7Your mace is bound to your UUID.",
            "&aActive at all levels", "&7Other players cannot pick it up."));
        inv.setItem(24, item(Material.ANVIL, "&b&lUnbreakable",
            "&7Your Soul Mace cannot lose durability.",
            "&aActive at all levels"));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    public void openUpgrades(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bUpgrade Workshop");
        fillFrame(inv);
        UUID id = player.getUniqueId();
        inv.setItem(4, item(Material.SMITHING_TABLE, "&b&lSOUL UPGRADE WORKSHOP",
            "&7Spend points earned from mace level-ups.",
            "&7Available points: &b" + maces.getUpgradePoints(id),
            "&8Purchases are permanent."));
        addUpgrade(inv, 11, id, "power", Material.DIAMOND_SWORD, "&b&lSoul Power",
            "&7+" + format(maces.getUpgradeLevel(id, "power") * 1.5) + "% mace damage",
            "&7Each rank adds &b1.5%&7 damage.");
        addUpgrade(inv, 13, id, "harvest", Material.EXPERIENCE_BOTTLE, "&b&lSoul Harvest",
            "&7+" + (maces.getUpgradeLevel(id, "harvest") * 2) + " XP per kill",
            "&7Each rank adds &b2 XP&7 per player kill.");
        addUpgrade(inv, 15, id, "guard", Material.SHIELD, "&b&lSoul Guard",
            "&7" + maces.getUpgradeLevel(id, "guard") + "% less incoming damage",
            "&7Each rank reduces damage by &b1%&7 while carrying your mace.");
        addUpgrade(inv, 22, id, "momentum", Material.FEATHER, "&b&lSoul Momentum",
            "&7+" + format(maces.getUpgradeLevel(id, "momentum") * 0.5) + "% damage per 5 streak",
            "&7Each rank adds &b0.5%&7 damage per 5-kill streak.");
        inv.setItem(31, item(Material.AMETHYST_SHARD, "&bUpgrade Points",
            "&f" + maces.getUpgradePoints(id) + " &7available",
            "&7Earn one whenever your mace levels up."));
        inv.setItem(36, backItem());
        openAnimated(player, inv);
    }

    private void addUpgrade(Inventory inv, int slot, UUID id, String key, Material icon,
                            String name, String effect, String description) {
        int rank = maces.getUpgradeLevel(id, key);
        int max = key.equals("momentum") ? 5 : 10;
        int cost = maces.getUpgradeCost(id, key);
        boolean capped = rank >= max;
        boolean affordable = maces.getUpgradePoints(id) >= cost;
        inv.setItem(slot, item(capped ? Material.NETHER_STAR : affordable ? icon : Material.GRAY_DYE,
            name, "&7Rank: &b" + rank + "&8/&b" + max, effect, description,
            capped ? "&aMAX RANK REACHED" : "&7Next rank cost: &b" + cost + " point(s)",
            capped ? "&8Fully upgraded" : affordable ? "&eClick to purchase" : "&cNot enough points"));
    }

    public void openSettings(Player player) {
        Inventory inv = menu(player, 27, "&0Soul Mace &8| &bSettings");
        fillFrame(inv);
        boolean notifications = maces.notificationsEnabled(player.getUniqueId());
        boolean sounds = maces.soundsEnabled(player.getUniqueId());
        inv.setItem(11, item(notifications ? Material.LIME_DYE : Material.GRAY_DYE,
            "&bKill Notifications", "&7Show XP and kill updates in chat.",
            notifications ? "&aEnabled" : "&cDisabled", "&eClick to toggle"));
        inv.setItem(15, item(sounds ? Material.NOTE_BLOCK : Material.BARRIER,
            "&bLevel-Up Sounds", "&7Play a sound when you level up.",
            sounds ? "&aEnabled" : "&cDisabled", "&eClick to toggle"));
        inv.setItem(22, backItem());
        openAnimated(player, inv);
    }

    public void openAdmin(Player player) {
        Inventory inv = menu(player, 27, "&0Soul Mace &8| &cAdmin");
        fillFrame(inv);
        inv.setItem(11, item(Material.REDSTONE, "&cReload Configuration",
            "&7Reloads config.yml without restarting.", "&eClick to execute"));
        inv.setItem(15, item(Material.BOOK, "&bPlugin Information",
            "&7Data storage: &fplayers.yml", "&7Progression: &fPermanent",
            "&7Version: &f" + plugin.getDescription().getVersion()));
        inv.setItem(22, backItem());
        openAnimated(player, inv);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        // Consistent tactile feedback for every click inside a Soul Mace menu.
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.15f);
        int slot = event.getRawSlot();
        String title = ChatColor.stripColor(event.getView().getTitle());
        if (title.endsWith("Main Menu")) {
            switch (slot) {
                case 10 -> openMace(player);
                case 12 -> openProgression(player);
                case 14 -> openMilestones(player);
                case 16 -> openLeaderboard(player);
                case 20 -> openAbilities(player);
                case 22 -> openUpgrades(player);
                case 24 -> enchants.openShop(player);
                case 28 -> openTrials(player);
                case 30 -> openRelics(player);
                case 31 -> openSettings(player);
                case 32 -> openPrestige(player);
                case 40 -> { if (player.hasPermission("jettmace.admin")) openAdmin(player); }
                default -> { }
            }
        } else if (title.endsWith("Prestige")) {
            if (slot == 22) {
                if (!maces.prestige(player)) player.sendMessage(color(PREFIX + "&cReach level 100 and have prestige ranks remaining to ascend."));
                openPrestige(player);
            } else if (slot == 36) openMain(player);
        } else if (title.endsWith("Soul Trials")) {
            if (slot == 36) openMain(player);
        } else if (title.endsWith("Relic Archive")) {
            if (slot == 36) openMain(player);
        } else if (title.endsWith("Upgrade Workshop")) {
            String upgrade = switch (slot) {
                case 11 -> "power";
                case 13 -> "harvest";
                case 15 -> "guard";
                case 22 -> "momentum";
                default -> "";
            };
            if (!upgrade.isEmpty()) {
                if (maces.purchaseUpgrade(player.getUniqueId(), upgrade)) {
                    player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.8f, 1.2f);
                } else {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
                    player.sendMessage(color(PREFIX + "&cYou need more upgrade points or this upgrade is maxed."));
                }
                openUpgrades(player);
            } else if (slot == 36) {
                openMain(player);
            }
        } else if (slot == 36 || slot == 49 || slot == 22 && (title.endsWith("Settings") || title.endsWith("Admin") || title.endsWith("Abilities"))) {
            if (title.endsWith("Main Menu")) return;
            openMain(player);
        } else if (title.endsWith("Settings")) {
            if (slot == 11) {
                maces.toggleNotifications(player.getUniqueId());
                openSettings(player);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            } else if (slot == 15) {
                maces.toggleSounds(player.getUniqueId());
                openSettings(player);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
            }
        } else if (title.endsWith("Admin") && slot == 11 && player.hasPermission("jettmace.admin")) {
            plugin.reloadConfig();
            player.sendMessage(color(PREFIX + "&aConfiguration reloaded."));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        }
    }


    private void openAnimated(Player player, Inventory inv) {
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.4f, 1.5f);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.3f, 1.2f);

        // A continuous light sweep travels around the frame until the player leaves this menu.
        Material[] wave = {Material.BLUE_STAINED_GLASS_PANE, Material.BLUE_STAINED_GLASS_PANE,
            Material.CYAN_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.WHITE_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.CYAN_STAINED_GLASS_PANE, Material.BLUE_STAINED_GLASS_PANE};
        int[] phase = {0};
        final org.bukkit.scheduler.BukkitTask[] animation = new org.bukkit.scheduler.BukkitTask[1];
        animation[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || player.getOpenInventory().getTopInventory() != inv) {
                animation[0].cancel();
                return;
            }
            int rows = inv.getSize() / 9;
            for (int slot = 0; slot < inv.getSize(); slot++) {
                int border = borderIndex(slot, rows);
                if (border < 0) continue;
                int colorIndex = Math.floorMod(border - phase[0], wave.length);
                inv.setItem(slot, item(wave[colorIndex], " "));
            }
            phase[0]++;
            player.updateInventory();
        }, 0L, 3L);
    }

    private int borderIndex(int slot, int rows) {
        int row = slot / 9;
        int column = slot % 9;
        if (row == 0) return column;
        if (row == rows - 1) return 9 + (rows - 2) + (8 - column);
        if (column == 8) return 9 + row - 1;
        if (column == 0) return 9 + (rows - 2) + 9 + (rows - 2 - row);
        return -1;
    }

    private Inventory menu(Player player, int size, String title) {
        return Bukkit.createInventory(new MenuHolder(), size, color(title));
    }

    private void fillFrame(Inventory inv) {
        ItemStack pane = item(Material.BLUE_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (i < 9 || i >= inv.getSize() - 9 || i % 9 == 0 || i % 9 == 8) inv.setItem(i, pane);
        }
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(color(name));
        List<String> lines = new ArrayList<>();
        for (String line : lore) lines.add(color(line));
        meta.setLore(lines);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack backItem() {
        return item(Material.ARROW, "&b&lBack", "&7Return to the main menu.");
    }

    private String progressBar(int current, int max) {
        int filled = max <= 0 ? 0 : Math.min(10, (int) Math.floor((double) current / max * 10));
        return "&b" + "▰".repeat(filled) + "&8" + "▱".repeat(10 - filled);
    }

    private int countCompleted(int kills, int[] targets) {
        int count = 0;
        for (int target : targets) if (kills >= target) count++;
        return count;
    }

    private String safeName(OfflinePlayer player) {
        String name = player.getName();
        return name == null ? player.getUniqueId().toString().substring(0, 8) : name;
    }

    private String format(double value) {
        return String.format(java.util.Locale.US, "%.1f", value);
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', value);
    }

    private static final class MenuHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}
