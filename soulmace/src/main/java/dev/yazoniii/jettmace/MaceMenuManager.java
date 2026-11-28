package dev.yazoniii.jettmace;

import java.util.ArrayList;
import java.util.Comparator;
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

    public MaceMenuManager(JettMacePlugin plugin, MaceManager maces) {
        this.plugin = plugin;
        this.maces = maces;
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
        inv.setItem(31, item(Material.COMPARATOR, "&3&lSettings", "&7Personalise notifications and sounds.", "&eClick to open"));
        if (player.hasPermission("jettmace.admin")) {
            inv.setItem(40, item(Material.COMMAND_BLOCK, "&c&lAdmin Panel", "&7Plugin controls and diagnostics.", "&eClick to open"));
        }
        player.openInventory(inv);
    }

    public void openMace(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bYour Mace");
        fillFrame(inv);
        int level = maces.getLevel(player.getUniqueId());
        int xp = maces.getXp(player.getUniqueId());
        int needed = maces.getXpRequired(level);
        double bonus = maces.getDamageBonus(player.getUniqueId());
        inv.setItem(4, item(Material.MACE, "&b&lSOUL MACE &8• &fLevel " + level,
            "&7Bound permanently to you.", "&7Unbreakable &8• &7Owner-locked"));
        inv.setItem(11, item(Material.PLAYER_HEAD, "&bKills", "&f" + maces.getKills(player.getUniqueId()),
            "&7Every player kill adds progression."));
        inv.setItem(13, item(Material.EXPERIENCE_BOTTLE, "&bExperience", "&f" + xp + " &8/ &f" + needed + " XP",
            progressBar(xp, needed), "&7Next level: &b" + Math.max(0, needed - xp) + " XP"));
        inv.setItem(15, item(Material.IRON_SWORD, "&bDamage Bonus", "&f+" + format(bonus) + "%",
            "&7Applied while holding your Soul Mace."));
        inv.setItem(22, item(Material.BLAZE_POWDER, "&bCurrent Kill Streak", "&f" + maces.getStreak(player.getUniqueId()),
            "&7Resets when you die."));
        inv.setItem(36, backItem());
        player.openInventory(inv);
    }

    public void openProgression(Player player) {
        Inventory inv = menu(player, 45, "&0Soul Mace &8| &bProgression");
        fillFrame(inv);
        int level = maces.getLevel(player.getUniqueId());
        inv.setItem(4, item(Material.ENCHANTED_BOOK, "&b&lPROGRESSION TREE",
            "&7Track the level milestones on your path.", "&7Current level: &b" + level));
        int[] levels = {2, 5, 10, 15, 20, 30, 40};
        Material[] icons = {Material.IRON_SWORD, Material.SHIELD, Material.FEATHER,
            Material.DIAMOND, Material.NETHER_STAR, Material.BEACON, Material.DRAGON_BREATH};
        String[] names = {"Sharpened Core", "Soul Guard", "Momentum", "Deep Reserves",
            "Hunter's Mark", "Ascendant", "Apex"};
        for (int i = 0; i < levels.length; i++) {
            boolean unlocked = level >= levels[i];
            inv.setItem(10 + i, item(unlocked ? icons[i] : Material.GRAY_DYE,
                (unlocked ? "&b&l" : "&8") + names[i],
                "&7Unlocks at level &b" + levels[i],
                unlocked ? "&aUNLOCKED" : "&cLOCKED",
                "&8Level milestone"));
        }
        inv.setItem(31, item(Material.EXPERIENCE_BOTTLE, "&bLevel Progress",
            "&7Current level: &f" + level,
            "&7XP: &b" + maces.getXp(player.getUniqueId()) + "&7/&b" + maces.getXpRequired(level)));
        inv.setItem(36, backItem());
        player.openInventory(inv);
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
        player.openInventory(inv);
    }

    public void openLeaderboard(Player player) {
        Inventory inv = menu(player, 54, "&0Soul Mace &8| &bLeaderboard");
        fillFrame(inv);
        inv.setItem(4, item(Material.GOLDEN_HELMET, "&b&lTOP MACE HUNTERS", "&7Ranked by permanent player kills."));
        List<OfflinePlayer> players = new ArrayList<>(List.of(Bukkit.getOfflinePlayers()));
        players.sort(Comparator.comparingInt((OfflinePlayer p) -> maces.getKills(p.getUniqueId())).reversed());
        int slot = 10;
        int rank = 1;
        for (OfflinePlayer target : players) {
            if (rank > 10) break;
            int kills = maces.getKills(target.getUniqueId());
            if (kills <= 0) continue;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                meta.setDisplayName(color("&b#" + rank + " &f" + safeName(target)));
                meta.setLore(List.of(color("&7Kills: &c" + kills),
                    color("&7Level: &b" + maces.getLevel(target.getUniqueId()))));
                head.setItemMeta(meta);
            }
            inv.setItem(slot++, head);
            if (slot == 17) slot = 19;
            if (slot == 26) slot = 28;
            if (slot == 35) slot = 37;
            rank++;
        }
        if (rank == 1) inv.setItem(22, item(Material.PAPER, "&7No rankings yet", "&7Player kills will appear here."));
        inv.setItem(49, backItem());
        player.openInventory(inv);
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
        player.openInventory(inv);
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
        player.openInventory(inv);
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
        player.openInventory(inv);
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
        player.openInventory(inv);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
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
                case 31 -> openSettings(player);
                case 40 -> { if (player.hasPermission("jettmace.admin")) openAdmin(player); }
                default -> { }
            }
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
