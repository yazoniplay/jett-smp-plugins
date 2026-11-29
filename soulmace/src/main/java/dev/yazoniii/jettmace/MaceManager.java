package dev.yazoniii.jettmace;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EnchantingInventory;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class MaceManager implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey ownerKey;
    private final NamespacedKey mannequinKey;
    private final NamespacedKey mannequinHealthKey;
    private final File dataFile;
    private final YamlConfiguration data;
    private final Map<UUID, Progress> progress = new HashMap<>();

    public MaceManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "soul_mace_owner");
        this.mannequinKey = new NamespacedKey(plugin, "soul_mace_test_mannequin");
        this.mannequinHealthKey = new NamespacedKey(plugin, "soul_mace_test_mannequin_health");
        this.dataFile = new File(plugin.getDataFolder(), "players.yml");
        this.data = YamlConfiguration.loadConfiguration(dataFile);
    }


    public boolean giveMace(Player target) {
        if (hasPlayersMace(target)) return false;
        ItemStack mace = createMace(target);
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(mace);
        if (!overflow.isEmpty()) return false;
        return true;
    }

    public void spawnTestMannequin(Location location) {
        ArmorStand stand = location.getWorld().spawn(location, ArmorStand.class, mannequin -> {
            mannequin.setCustomName(color("&b&lSOUL MACE TEST MANNEQUIN &8[&a100&7/&a100 HP&8]"));
            mannequin.setCustomNameVisible(true);
            mannequin.setArms(true);
            mannequin.setBasePlate(false);
            mannequin.setGravity(false);
            mannequin.setInvulnerable(false);
            mannequin.setPersistent(true);
            mannequin.setCanPickupItems(false);
            mannequin.getPersistentDataContainer().set(mannequinKey, PersistentDataType.BYTE, (byte) 1);
            mannequin.getPersistentDataContainer().set(mannequinHealthKey, PersistentDataType.DOUBLE, 100.0);
        });
    }

    public int removeTestMannequins(World world) {
        int removed = 0;
        for (Entity entity : world.getEntities()) {
            if (entity instanceof ArmorStand stand
                && stand.getPersistentDataContainer().has(mannequinKey, PersistentDataType.BYTE)) {
                stand.remove();
                removed++;
            }
        }
        return removed;
    }

    private boolean isTestMannequin(Entity entity) {
        return entity instanceof ArmorStand stand
            && stand.getPersistentDataContainer().has(mannequinKey, PersistentDataType.BYTE);
    }

    public int getKills(UUID uuid) { return getProgress(uuid).kills; }

    public int getAwakeningTier(UUID uuid) {
        int level = getLevel(uuid);
        if (level >= 50) return 5;
        if (level >= 40) return 4;
        if (level >= 30) return 3;
        if (level >= 20) return 2;
        if (level >= 10) return 1;
        return 0;
    }

    public String getAwakeningName(UUID uuid) {
        return switch (getAwakeningTier(uuid)) {
            case 1 -> "Azure Awakening";
            case 2 -> "Astral Awakening";
            case 3 -> "Eclipse Awakening";
            case 4 -> "Celestial Awakening";
            case 5 -> "Sovereign Awakening";
            default -> "Dormant";
        };
    }

    public int getRelicCount(UUID uuid) {
        int level = getLevel(uuid);
        int count = 0;
        for (int milestone : new int[]{10, 20, 30, 40, 50}) if (level >= milestone) count++;
        return count;
    }

    public boolean hasRelic(UUID uuid, int index) {
        int[] milestones = {10, 20, 30, 40, 50};
        return index >= 0 && index < milestones.length && getLevel(uuid) >= milestones[index];
    }

    private String dailyDate() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    private String weeklyDate() {
        LocalDate now = LocalDate.now(ZoneOffset.UTC);
        int week = now.get(WeekFields.ISO.weekOfWeekBasedYear());
        int year = now.get(WeekFields.ISO.weekBasedYear());
        return year + "-W" + week;
    }

    private void prepareTrials(UUID uuid) {
        String base = uuid + ".trials";
        String today = dailyDate();
        if (!today.equals(data.getString(base + ".daily.date", ""))) {
            data.set(base + ".daily.date", today);
            data.set(base + ".daily.progress", 0);
            data.set(base + ".daily.claimed", false);
        }
        String week = weeklyDate();
        if (!week.equals(data.getString(base + ".weekly.date", ""))) {
            data.set(base + ".weekly.date", week);
            data.set(base + ".weekly.progress", 0);
            data.set(base + ".weekly.claimed", false);
        }
    }

    public int getDailyTrialTarget() {
        int base = Math.max(1, plugin.getConfig().getInt("trials.daily-kills", 4));
        int rotation = LocalDate.now(ZoneOffset.UTC).getDayOfYear() % 3;
        return Math.max(1, base - 1 + rotation);
    }

    public String getDailyTrialName() {
        return switch (LocalDate.now(ZoneOffset.UTC).getDayOfYear() % 3) {
            case 0 -> "Hunter's Call";
            case 1 -> "Rift Pursuit";
            default -> "Soul Surge";
        };
    }

    public int getWeeklyTrialTarget() {
        return Math.max(getDailyTrialTarget(), plugin.getConfig().getInt("trials.weekly-kills", 15));
    }
    public int getDailyTrialEssenceReward() { return Math.max(0, plugin.getConfig().getInt("trials.daily-essence", 18)); }
    public int getDailyTrialXpReward() { return Math.max(0, plugin.getConfig().getInt("trials.daily-xp", 25)); }
    public int getWeeklyTrialEssenceReward() { return Math.max(0, plugin.getConfig().getInt("trials.weekly-essence", 65)); }
    public int getWeeklyTrialXpReward() { return Math.max(0, plugin.getConfig().getInt("trials.weekly-xp", 90)); }

    public int getDailyTrialProgress(UUID uuid) {
        prepareTrials(uuid);
        return data.getInt(uuid + ".trials.daily.progress", 0);
    }

    public int getWeeklyTrialProgress(UUID uuid) {
        prepareTrials(uuid);
        return data.getInt(uuid + ".trials.weekly.progress", 0);
    }

    public boolean isDailyTrialComplete(UUID uuid) {
        prepareTrials(uuid);
        return data.getBoolean(uuid + ".trials.daily.claimed", false);
    }

    public boolean isWeeklyTrialComplete(UUID uuid) {
        prepareTrials(uuid);
        return data.getBoolean(uuid + ".trials.weekly.claimed", false);
    }

    private void updateTrials(Player player, Progress p) {
        UUID uuid = player.getUniqueId();
        prepareTrials(uuid);
        String base = uuid + ".trials";
        int daily = Math.min(getDailyTrialTarget(), data.getInt(base + ".daily.progress", 0) + 1);
        data.set(base + ".daily.progress", daily);
        if (daily >= getDailyTrialTarget() && !data.getBoolean(base + ".daily.claimed", false)) {
            data.set(base + ".daily.claimed", true);
            int essence = getDailyTrialEssenceReward();
            int xp = getDailyTrialXpReward();
            p.essence += essence;
            p.xp += xp;
            player.sendTitle(color("&b&lDAILY TRIAL COMPLETE"), color("&f+" + essence + " Soul Essence &8• &b+" + xp + " XP"), 5, 35, 10);
            player.sendMessage(color("&8[&bSOUL TRIALS&8] &aDaily trial completed. &d+" + essence + " Essence &8• &b+" + xp + " XP"));
            player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 30, 0.5, 0.7, 0.5, 0.08);
            player.getWorld().spawnParticle(org.bukkit.Particle.FIREWORK, player.getLocation().add(0, 1, 0), 18, 0.45, 0.6, 0.45, 0.05);
            if (soundsEnabled(uuid)) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.25f);
        }

        int weekly = Math.min(getWeeklyTrialTarget(), data.getInt(base + ".weekly.progress", 0) + 1);
        data.set(base + ".weekly.progress", weekly);
        if (weekly >= getWeeklyTrialTarget() && !data.getBoolean(base + ".weekly.claimed", false)) {
            data.set(base + ".weekly.claimed", true);
            int essence = getWeeklyTrialEssenceReward();
            int xp = getWeeklyTrialXpReward();
            p.essence += essence;
            p.xp += xp;
            player.sendTitle(color("&d&lWEEKLY TRIAL COMPLETE"), color("&f+" + essence + " Soul Essence &8• &b+" + xp + " XP"), 5, 40, 10);
            player.sendMessage(color("&8[&bSOUL TRIALS&8] &dWeekly trial completed. &d+" + essence + " Essence &8• &b+" + xp + " XP"));
            player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 55, 0.7, 0.9, 0.7, 0.1);
            player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, player.getLocation().add(0, 1, 0), 35, 0.55, 0.8, 0.55, 0.04);
            if (soundsEnabled(uuid)) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.9f);
        }
    }
    // Developer-only hooks reuse the production progression data and presentation effects.
    public void testSetLevel(Player player, int requestedLevel) {
        Progress p = getProgress(player.getUniqueId());
        int oldLevel = p.level;
        p.level = Math.max(1, Math.min(100, requestedLevel));
        p.xp = 0;
        if (p.level > oldLevel) p.upgradePoints += p.level - oldLevel;
        refreshMace(player);
        save();
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &7Level set to &b" + p.level + "&7."));
        if (p.level > oldLevel) showLevelUpVisual(player, p.level);
    }

    public void testAddXp(Player player, int amount) {
        if (amount <= 0) return;
        Progress p = getProgress(player.getUniqueId());
        p.xp += Math.min(amount, 1000000);
        int levels = 0;
        while (p.level < 100 && p.xp >= xpForNextLevel(p.level)) {
            p.xp -= xpForNextLevel(p.level);
            p.level++;
            p.upgradePoints++;
            levels++;
        }
        if (p.level >= 100) p.xp = 0;
        refreshMace(player);
        save();
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &7Added &b" + amount + " XP&7. Level: &b" + p.level));
        if (levels > 0) showLevelUpVisual(player, p.level);
    }

    private void showLevelUpVisual(Player player, int level) {
        player.sendTitle(color("&b&lLEVEL UP!"), color("&fSoul Mace &bLevel " + level + " &8• &eDeveloper preview"), 8, 45, 14);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 45, 0.6, 0.9, 0.6, 0.12);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, player.getLocation().add(0, 1, 0), 30, 0.5, 0.75, 0.5, 0.05);
        if (soundsEnabled(player.getUniqueId())) {
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.5f);
        }
    }

    public boolean testAchievement(Player player, String id) {
        String name = switch (id.toLowerCase(java.util.Locale.ROOT)) {
            case "first_blood", "first-blood", "1" -> "First Blood";
            case "getting_started", "getting-started", "10" -> "Getting Started";
            case "rising_hunter", "rising-hunter", "25" -> "Rising Hunter";
            case "veteran", "50" -> "Veteran";
            case "centurion", "100" -> "Centurion";
            case "elite_hunter", "elite-hunter", "250" -> "Elite Hunter";
            case "legend", "500" -> "Legend";
            case "mythic", "1000" -> "Mythic";
            default -> null;
        };
        if (name == null) return false;
        showAchievement(player, name);
        return true;
    }

    public boolean testAwakening(Player player, int tier) {
        if (tier < 1 || tier > 5) return false;
        String[] names = {"Azure Awakening", "Astral Awakening", "Eclipse Awakening", "Celestial Awakening", "Sovereign Awakening"};
        org.bukkit.Particle particle = tier >= 4 ? org.bukkit.Particle.END_ROD : tier >= 2 ? org.bukkit.Particle.ENCHANT : org.bukkit.Particle.SOUL;
        player.sendTitle(color("&b&l" + names[tier - 1].toUpperCase(java.util.Locale.ROOT)), color("&fAwakening Tier &b" + tier + " &8• &ePreview"), 5, 45, 12);
        player.getWorld().spawnParticle(particle, player.getLocation().add(0, 1, 0), 35 + tier * 8, 0.55, 0.9, 0.55, 0.06);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 12 + tier * 5, 0.45, 0.7, 0.45, 0.07);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 0.8f + tier * 0.2f);
        return true;
    }

    public boolean testRelic(Player player, int index) {
        String[] relics = {"Azure Heart", "Astral Compass", "Eclipse Sigil", "Celestial Core", "Sovereign Crown"};
        if (index < 1 || index > relics.length) return false;
        player.sendTitle(color("&d&lRELIC DISCOVERED"), color("&f" + relics[index - 1] + " &8• &bArchive preview"), 5, 45, 12);
        player.sendMessage(color("&8[&bRELIC ARCHIVE&8] &d✦ &fDiscovered: &b&l" + relics[index - 1] + " &8(&7visual test only&8)"));
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 65, 0.65, 0.9, 0.65, 0.1);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, player.getLocation().add(0, 1, 0), 45, 0.55, 0.8, 0.55, 0.05);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.4f);
        return true;
    }

    public boolean testCompleteTrial(Player player, boolean weekly) {
        UUID uuid = player.getUniqueId();
        prepareTrials(uuid);
        String path = uuid + ".trials." + (weekly ? "weekly" : "daily");
        boolean claimed = data.getBoolean(path + ".claimed", false);
        data.set(path + ".progress", weekly ? getWeeklyTrialTarget() : getDailyTrialTarget());
        data.set(path + ".claimed", true);
        if (!claimed) {
            Progress p = getProgress(uuid);
            int essence = weekly ? getWeeklyTrialEssenceReward() : getDailyTrialEssenceReward();
            int xp = weekly ? getWeeklyTrialXpReward() : getDailyTrialXpReward();
            p.essence += essence;
            p.xp += xp;
            player.sendMessage(color("&8[&bSOUL TRIALS&8] &aTest completion granted &d+" + essence + " Essence &8• &b+" + xp + " XP&a."));
        } else player.sendMessage(color("&8[&bSOUL TRIALS&8] &eAlready claimed this period. Showing visuals only."));
        player.sendTitle(color(weekly ? "&d&lWEEKLY TRIAL COMPLETE" : "&b&lDAILY TRIAL COMPLETE"), color("&fDeveloper preview &8• &dSoul Trials"), 5, 40, 10);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), weekly ? 55 : 30, 0.7, 0.9, 0.7, 0.1);
        player.getWorld().spawnParticle(weekly ? org.bukkit.Particle.END_ROD : org.bukkit.Particle.FIREWORK, player.getLocation().add(0, 1, 0), weekly ? 35 : 18, 0.55, 0.8, 0.55, 0.05);
        if (soundsEnabled(uuid)) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, weekly ? 0.9f : 1.25f);
        save();
        return true;
    }

    public boolean testEnchant(Player player, String enchant) {
        String key = enchant.toLowerCase(java.util.Locale.ROOT);
        if (!applyCustomEnchant(player.getUniqueId(), key)) return false;
        refreshMace(player);
        int rank = getEnchantLevel(player.getUniqueId(), key);
        player.sendTitle(color("&b&lABILITY AWAKENED"), color("&f" + key.replace('_', ' ').toUpperCase(java.util.Locale.ROOT) + " &8• &dRank " + rank + " &8(Preview)"), 5, 35, 10);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 42, 0.55, 0.8, 0.55, 0.08);
        player.getWorld().spawnParticle(org.bukkit.Particle.ENCHANT, player.getLocation().add(0, 1, 0), 55, 0.65, 0.9, 0.65, 0.9);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, player.getLocation().add(0, 1, 0), 24, 0.45, 0.7, 0.45, 0.03);
        if (soundsEnabled(player.getUniqueId())) {
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.2f);
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.6f);
        }
        save();
        return true;
    }

    public void testSetStreak(Player player, int streak) {
        Progress p = getProgress(player.getUniqueId());
        p.streak = Math.max(0, Math.min(1000, streak));
        int value = p.streak;
        int reward = value >= 20 ? 25 : value >= 10 ? 12 : value >= 5 ? 5 : 0;
        player.sendTitle(color("&d&lSOUL STREAK " + value), color(reward > 0 ? "&f+" + reward + " Soul Essence &8• &ePreview" : "&7Streak visual preview"), 3, 28, 8);
        player.getWorld().spawnParticle(org.bukkit.Particle.CRIT, player.getLocation().add(0, 1, 0), 24 + Math.min(value, 40), 0.45, 0.65, 0.45, 0.18);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 12 + Math.min(value, 40), 0.4, 0.6, 0.4, 0.05);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f + (Math.min(value, 20) / 20f));
        save();
    }

    public boolean testSetUpgrade(Player player, String upgrade, int level) {
        String key = upgrade.toLowerCase(java.util.Locale.ROOT);
        int max = switch (key) { case "power", "harvest", "guard" -> 10; case "momentum" -> 5; default -> 0; };
        if (max == 0 || level < 0 || level > max) return false;
        data.set(player.getUniqueId() + ".upgrades." + key, level);
        refreshMace(player);
        save();
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &7Upgrade &b" + key + " &7set to &e" + level));
        return true;
    }

    private void testTrialVisual(Player player, boolean weekly) {
        player.sendTitle(color(weekly ? "&d&lWEEKLY TRIAL COMPLETE" : "&b&lDAILY TRIAL COMPLETE"), color("&fDeveloper visual preview &8• &dSoul Trials"), 5, 40, 10);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), weekly ? 55 : 30, 0.7, 0.9, 0.7, 0.1);
        player.getWorld().spawnParticle(weekly ? org.bukkit.Particle.END_ROD : org.bukkit.Particle.FIREWORK, player.getLocation().add(0, 1, 0), weekly ? 35 : 18, 0.55, 0.8, 0.55, 0.05);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, weekly ? 0.9f : 1.25f);
    }

    private void testStreakVisual(Player player, int value) {
        int safe = Math.max(0, Math.min(value, 1000));
        int reward = safe >= 20 ? 25 : safe >= 10 ? 12 : safe >= 5 ? 5 : 0;
        player.sendTitle(color("&d&lSOUL STREAK " + safe), color(reward > 0 ? "&f+" + reward + " Soul Essence &8• &ePreview only" : "&7Streak visual preview"), 3, 28, 8);
        player.getWorld().spawnParticle(org.bukkit.Particle.CRIT, player.getLocation().add(0, 1, 0), 24 + Math.min(safe, 40), 0.45, 0.65, 0.45, 0.18);
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 12 + Math.min(safe, 40), 0.4, 0.6, 0.4, 0.05);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f + (Math.min(safe, 20) / 20f));
    }

    public void testPreviewVisual(Player player, String effect) {
        switch (effect.toLowerCase(java.util.Locale.ROOT)) {
            case "achievement" -> testAchievement(player, "first_blood");
            case "levelup", "level-up" -> showLevelUpVisual(player, getLevel(player.getUniqueId()) + 1);
            case "awakening" -> testAwakening(player, 5);
            case "relic" -> testRelic(player, 5);
            case "daily", "trial-daily" -> testTrialVisual(player, false);
            case "weekly", "trial-weekly" -> testTrialVisual(player, true);
            case "streak" -> testStreakVisual(player, 20);
            case "enchant" -> {
                player.sendTitle(color("&d&lSOUL ENCHANT FORGE"), color("&fRift Edge • Soulfire • Echo Burst"), 5, 35, 10);
                player.getWorld().spawnParticle(org.bukkit.Particle.ENCHANT, player.getLocation().add(0, 1, 0), 65, 0.65, 0.9, 0.65, 0.9);
                player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 24, 0.45, 0.7, 0.45, 0.06);
            }
            default -> player.sendMessage(color("&cUnknown visual. Use achievement, levelup, awakening, relic, daily, weekly, streak or enchant."));
        }
    }

    public void runTestVisualSuite(Player player) {
        UUID uuid = player.getUniqueId();
        Progress p = getProgress(uuid);
        String[] names = {"Level data", "XP data", "Kill data", "Streak data", "Essence data",
            "Rift Edge rank", "Soulfire rank", "Echo Burst rank", "Power upgrade",
            "Harvest upgrade", "Guard upgrade", "Momentum upgrade"};
        boolean[] checks = {p.level >= 1, p.xp >= 0, p.kills >= 0, p.streak >= 0, p.essence >= 0,
            getEnchantLevel(uuid, "rift_edge") >= 0 && getEnchantLevel(uuid, "rift_edge") <= 3,
            getEnchantLevel(uuid, "soulfire") >= 0 && getEnchantLevel(uuid, "soulfire") <= 3,
            getEnchantLevel(uuid, "echo_burst") >= 0 && getEnchantLevel(uuid, "echo_burst") <= 3,
            getUpgradeLevel(uuid, "power") >= 0 && getUpgradeLevel(uuid, "power") <= 10,
            getUpgradeLevel(uuid, "harvest") >= 0 && getUpgradeLevel(uuid, "harvest") <= 10,
            getUpgradeLevel(uuid, "guard") >= 0 && getUpgradeLevel(uuid, "guard") <= 10,
            getUpgradeLevel(uuid, "momentum") >= 0 && getUpgradeLevel(uuid, "momentum") <= 5};
        int passed = 0;
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &fRunning 12 progression integrity checks..."));
        for (int i = 0; i < checks.length; i++) {
            if (checks[i]) passed++;
            player.sendMessage(color((checks[i] ? "&aPASS &7" : "&cFAIL &7") + names[i]));
        }
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &fDiagnostics: " + (checks.length - passed == 0 ? "&a" : "&c")
            + passed + "&7/&f" + checks.length + " checks passed."));
        String[] effects = {"achievement", "levelup", "awakening", "relic", "daily", "weekly", "streak", "enchant"};
        player.sendMessage(color("&8[&bSOUL MACE TEST&8] &aStarting visual preview sequence..."));
        for (int i = 0; i < effects.length; i++) {
            final String effect = effects[i];
            Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) testPreviewVisual(player, effect); }, i * 35L);
        }
    }
    public void adminSetCoins(Player target, int amount) {
        Progress p = getProgress(target.getUniqueId());
        p.essence = amount;
        save();
    }

    public void adminSetLevel(Player target, int level) {
        Progress p = getProgress(target.getUniqueId());
        int bounded = Math.max(1, Math.min(100, level));
        p.upgradePoints = Math.max(0, p.upgradePoints + bounded - p.level);
        p.level = bounded;
        p.xp = 0;
        refreshMace(target);
        save();
    }

    public void adminSetStreak(Player target, int streak) {
        Progress p = getProgress(target.getUniqueId());
        p.streak = Math.max(0, Math.min(1000000, streak));
        refreshMace(target);
        save();
    }

    public void adminResetProgress(Player target) {
        UUID uuid = target.getUniqueId();
        String path = uuid.toString();
        data.set(path + ".kills", 0);
        data.set(path + ".xp", 0);
        data.set(path + ".level", Math.max(1, plugin.getConfig().getInt("starting-level", 1)));
        data.set(path + ".streak", 0);
        data.set(path + ".upgrade-points", 0);
        data.set(path + ".essence", 0);
        data.set(path + ".prestige", 0);
        data.set(path + ".upgrades", null);
        data.set(path + ".enchants", null);
        data.set(path + ".trials", null);
        data.set(path + ".bounty", 0);
        progress.remove(uuid);
        getProgress(uuid);
        refreshMace(target);
        save();
    }

    public int getEssence(UUID uuid) { return getProgress(uuid).essence; }
    public int getPrestige(UUID uuid) { return getProgress(uuid).prestige; }
    public int getMaxLevel() { return 100; }

    public boolean claimDailyReward(Player player) {
        UUID uuid = player.getUniqueId();
        String key = "daily-rewards." + uuid;
        String today = dailyDate();
        if (today.equals(data.getString(key, ""))) return false;
        data.set(key, today);
        Progress p = getProgress(uuid);
        int coins = Math.max(0, plugin.getConfig().getInt("economy.daily-reward-coins", 100));
        p.essence += coins;
        save();
        player.sendTitle(color("&6&lDAILY REWARD"), color("&e+" + coins + " Jett Coins"), 5, 35, 10);
        player.sendMessage(color("&8[&6JETT SMP&8] &aDaily reward claimed: &e+" + coins + " Jett Coins&a. Come back tomorrow!"));
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 24, 0.45, 0.65, 0.45, 0.06);
        if (soundsEnabled(uuid)) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        return true;
    }

    public boolean prestige(Player player) {
        Progress p = getProgress(player.getUniqueId());
        int maxPrestige = Math.max(1, plugin.getConfig().getInt("progression.max-prestige", 10));
        if (p.level < 100 || p.prestige >= maxPrestige) return false;
        p.prestige++;
        p.level = 1;
        p.xp = 0;
        p.streak = 0;
        int points = Math.max(0, plugin.getConfig().getInt("progression.prestige-upgrade-points", 5));
        int coins = Math.max(0, plugin.getConfig().getInt("progression.prestige-coins", 500));
        int endgameBonus = p.prestige == 5 ? 1000 : p.prestige == 10 ? 2500 : 0;
        p.upgradePoints += points;
        p.essence += coins + endgameBonus;
        refreshMace(player);
        save();
        String prestigeTitle = p.prestige == 10 ? "SOVEREIGN REAPER" : p.prestige == 5 ? "ABYSS WALKER" : "PRESTIGE " + p.prestige;
        player.sendTitle(color("&d&l" + prestigeTitle), color("&fYour journey begins anew."), 8, 55, 16);
        player.sendMessage(color("&8[&dPRESTIGE&8] &aPrestige &d" + p.prestige + "&a unlocked! You kept your kills, coins, enchants and upgrades."));
        player.sendMessage(color("&8[&dPRESTIGE&8] &e+" + points + " upgrade points &8• &6+" + (coins + endgameBonus) + " Jett Coins"));
        if (p.prestige == 5 || p.prestige == 10) {
            player.sendMessage(color("&8[&dENDGAME&8] &6&l" + prestigeTitle + " &7title unlocked! Bonus: &6+" + endgameBonus + " Jett Coins."));
            player.getWorld().spawnParticle(org.bukkit.Particle.DRAGON_BREATH, player.getLocation().add(0, 1, 0), 90, 0.8, 1.0, 0.8, 0.08);
        }
        player.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 90, 0.8, 1.0, 0.8, 0.12);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, player.getLocation().add(0, 1, 0), 70, 0.7, 0.9, 0.7, 0.06);
        if (soundsEnabled(player.getUniqueId())) player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.7f);
        return true;
    }
    public int getCoins(UUID uuid) { return getProgress(uuid).essence; }
    public void addCoins(UUID uuid, int amount) { addEssence(uuid, amount); }
    public boolean spendCoins(UUID uuid, int amount) { return spendEssence(uuid, amount); }
    public int getBounty(UUID uuid) { return Math.max(0, data.getInt(uuid + ".bounty", 0)); }
    public boolean placeBounty(UUID target, int amount) {
        if (amount < 25 || amount > 5000) return false;
        data.set(target + ".bounty", Math.min(10000, getBounty(target) + amount));
        save();
        return true;
    }
    private int claimBounty(UUID target, UUID killer) {
        if (killer == null || killer.equals(target)) return 0;
        String cooldownPath = "bounty-claim-cooldowns." + target + "." + killer;
        long now = System.currentTimeMillis();
        long cooldown = Math.max(0L, plugin.getConfig().getLong("economy.bounty-claim-cooldown-minutes", 30L)) * 60_000L;
        long lastClaim = data.getLong(cooldownPath, 0L);
        if (cooldown > 0 && now - lastClaim < cooldown) return 0;
        int amount = getBounty(target);
        if (amount > 0) {
            data.set(target + ".bounty", 0);
            data.set(cooldownPath, now);
            save();
        }
        return amount;
    }
    public void addEssence(UUID uuid, int amount) {
        if (amount <= 0) return;
        Progress p = getProgress(uuid);
        p.essence += amount;
        save();
    }
    public boolean spendEssence(UUID uuid, int amount) {
        if (amount < 0) return false;
        Progress p = getProgress(uuid);
        if (p.essence < amount) return false;
        p.essence -= amount;
        save();
        return true;
    }
    public int getEnchantLevel(UUID uuid, String enchant) {
        return data.getInt(uuid + ".enchants." + enchant, 0);
    }
    public int getEnchantCost(UUID uuid, String enchant) {
        int rank = getEnchantLevel(uuid, enchant);
        int base = switch (enchant) {
            case "rift_edge" -> 45;
            case "soulfire" -> 55;
            case "echo_burst" -> 70;
            case "void_strike" -> 85;
            case "frostbite" -> 75;
            case "inferno" -> 80;
            default -> 0;
        };
        return base * (rank + 1);
    }
    public boolean applyCustomEnchant(UUID uuid, String enchant) {
        int max = switch (enchant) {
            case "rift_edge", "soulfire", "echo_burst", "void_strike", "frostbite", "inferno" -> 3;
            default -> 0;
        };
        if (max == 0) return false;
        int rank = getEnchantLevel(uuid, enchant);
        if (rank >= max) return false;
        data.set(uuid + ".enchants." + enchant, rank + 1);
        save();
        return true;
    }

    public boolean purchaseEnchant(UUID uuid, String enchant) {
        int max = switch (enchant) {
            case "rift_edge", "soulfire", "echo_burst", "void_strike", "frostbite", "inferno" -> 3;
            default -> 0;
        };
        Progress p = getProgress(uuid);
        int rank = getEnchantLevel(uuid, enchant);
        int cost = getEnchantCost(uuid, enchant);
        if (max == 0 || rank >= max || p.essence < cost) return false;
        p.essence -= cost;
        data.set(uuid + ".enchants." + enchant, rank + 1);
        save();
        return true;
    }
    public void refreshMace(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isPlayersMace(item, player.getUniqueId())) updateMace(item, player);
        }
    }
    public boolean isPlayersMaceItem(ItemStack item, UUID owner) {
        return isPlayersMace(item, owner);
    }

    public List<UUID> getLeaderboard() {
        List<UUID> ranked = new ArrayList<>();
        for (String key : data.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                if (data.getInt(key + ".kills", 0) > 0) ranked.add(id);
            } catch (IllegalArgumentException ignored) {
                // Ignore non-player configuration keys.
            }
        }
        ranked.sort(Comparator.comparingInt((UUID id) -> data.getInt(id + ".kills", 0)).reversed()
            .thenComparing(id -> {
                String name = Bukkit.getOfflinePlayer(id).getName();
                return name == null ? id.toString() : name.toLowerCase(java.util.Locale.ROOT);
            }));
        return ranked;
    }
    public int getXp(UUID uuid) { return getProgress(uuid).xp; }
    public int getLevel(UUID uuid) { return getProgress(uuid).level; }
    public int getStreak(UUID uuid) { return getProgress(uuid).streak; }
    public int getXpRequired(int level) { return xpForNextLevel(level); }
    public double getDamageBonus(int level) {
        return Math.max(0, level - 1) * Math.max(0, plugin.getConfig().getDouble("damage-percent-per-level", 2.0));
    }

    public double getDamageBonus(UUID uuid) {
        Progress p = getProgress(uuid);
        double levelBonus = getDamageBonus(p.level);
        double powerBonus = getUpgradeLevel(uuid, "power") * 1.5;
        double momentumBonus = (p.streak / 5) * getUpgradeLevel(uuid, "momentum") * 0.5;
        double riftBonus = getEnchantLevel(uuid, "rift_edge") * 2.5;
        double prestigeBonus = p.prestige * Math.max(0.0, plugin.getConfig().getDouble("progression.prestige-damage-percent", 1.5));
        return levelBonus + powerBonus + momentumBonus + riftBonus + prestigeBonus;
    }

    public int getUpgradePoints(UUID uuid) {
        return getProgress(uuid).upgradePoints;
    }

    public int getUpgradeLevel(UUID uuid, String upgrade) {
        return data.getInt(uuid + ".upgrades." + upgrade, 0);
    }

    public int getUpgradeCost(UUID uuid, String upgrade) {
        return getUpgradeLevel(uuid, upgrade) + 1;
    }

    public boolean purchaseUpgrade(UUID uuid, String upgrade) {
        int max = switch (upgrade) {
            case "power", "harvest", "guard" -> 10;
            case "momentum" -> 5;
            default -> 0;
        };
        Progress p = getProgress(uuid);
        int current = getUpgradeLevel(uuid, upgrade);
        int cost = current + 1;
        if (max == 0 || current >= max || p.upgradePoints < cost) return false;
        p.upgradePoints -= cost;
        data.set(uuid + ".upgrades." + upgrade, current + 1);
        save();
        return true;
    }

    public boolean notificationsEnabled(UUID uuid) {
        return data.getBoolean(uuid + ".settings.notifications", true);
    }
    public boolean soundsEnabled(UUID uuid) {
        return data.getBoolean(uuid + ".settings.sounds", true);
    }
    public void toggleNotifications(UUID uuid) {
        data.set(uuid + ".settings.notifications", !notificationsEnabled(uuid));
        save();
    }
    public void toggleSounds(UUID uuid) {
        data.set(uuid + ".settings.sounds", !soundsEnabled(uuid));
        save();
    }

    private Progress getProgress(UUID uuid) {
        return progress.computeIfAbsent(uuid, id -> {
            String path = id.toString();
            return new Progress(
                data.getInt(path + ".kills", 0),
                data.getInt(path + ".xp", plugin.getConfig().getInt("starting-xp", 0)),
                data.getInt(path + ".level", plugin.getConfig().getInt("starting-level", 1)),
                data.getInt(path + ".streak", 0),
                data.getInt(path + ".upgrade-points", 0),
                data.getInt(path + ".essence", 0),
                data.getInt(path + ".prestige", 0)
            );
        });
    }

    public void save() {
        for (Map.Entry<UUID, Progress> entry : progress.entrySet()) {
            String path = entry.getKey().toString();
            Progress p = entry.getValue();
            data.set(path + ".kills", p.kills);
            data.set(path + ".xp", p.xp);
            data.set(path + ".level", p.level);
            data.set(path + ".streak", p.streak);
            data.set(path + ".upgrade-points", p.upgradePoints);
            data.set(path + ".essence", p.essence);
            data.set(path + ".prestige", p.prestige);
        }
        try {
            data.save(dataFile);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save player progression: " + exception.getMessage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> ensureMace(event.getPlayer()));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> ensureMace(event.getPlayer()));
    }

    private void ensureMace(Player player) {
        ItemStack found = null;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isPlayersMace(item, player.getUniqueId())) {
                if (found == null) {
                    found = item;
                } else {
                    player.getInventory().remove(item);
                }
            }
        }

        if (found == null) {
            ItemStack mace = createMace(player);
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(mace);
            if (!overflow.isEmpty()) {
                player.sendMessage(color("&cYour Soul Mace is waiting. Make room in your inventory and rejoin."));
                return;
            }
            found = mace;
        }
        updateMace(found, player);
    }

    private ItemStack createMace(Player player) {
        ItemStack mace = new ItemStack(Material.MACE);
        ItemMeta meta = mace.getItemMeta();
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        mace.setItemMeta(meta);
        updateMace(mace, player);
        return mace;
    }

    private boolean isPlayersMace(ItemStack item, UUID owner) {
        if (item == null || item.getType() != Material.MACE || !item.hasItemMeta()) return false;
        String stored = item.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return owner.toString().equals(stored);
    }

    private boolean isSoulMace(ItemStack item) {
        return item != null && item.getType() == Material.MACE && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING);
    }

    private void updateMace(ItemStack item, Player player) {
        if (item == null || !item.hasItemMeta()) return;
        Progress p = getProgress(player.getUniqueId());
        ItemMeta meta = item.getItemMeta();
        int tier = getAwakeningTier(player.getUniqueId());
        String tierName = switch (tier) {
            case 1 -> "&b&l✦ Azure Soul Mace";
            case 2 -> "&d&l✦ Astral Soul Mace";
            case 3 -> "&5&l✦ Eclipse Soul Mace";
            case 4 -> "&e&l✦ Celestial Soul Mace";
            case 5 -> "&6&l✦ Sovereign Soul Mace";
            default -> plugin.getConfig().getString("mace-name", "&7&lDormant Soul Mace");
        };
        meta.setDisplayName(color(tierName));
        String modelTier = switch (tier) {
            case 1 -> "azure";
            case 2 -> "astral";
            case 3 -> "eclipse";
            case 4 -> "celestial";
            case 5 -> "sovereign";
            default -> "dormant";
        };
        int modelColor = switch (tier) {
            case 1 -> 0x22D3EE;
            case 2 -> 0xA78BFA;
            case 3 -> 0x7C3AED;
            case 4 -> 0xFBBF24;
            case 5 -> 0xFF6B35;
            default -> 0x778899;
        };
        if (plugin.getConfig().getBoolean("resource-pack.enabled", false)) {
            meta.setItemModel(new NamespacedKey(plugin, "soul_mace"));
            org.bukkit.inventory.meta.components.CustomModelDataComponent modelData = meta.getCustomModelDataComponent();
            modelData.setStrings(java.util.List.of(modelTier));
            modelData.setColors(java.util.List.of(org.bukkit.Color.fromRGB(modelColor)));
            meta.setCustomModelDataComponent(modelData);
        } else {
            // Keep the vanilla mace model until the matching client pack is installed.
            meta.setItemModel(null);
            meta.setCustomModelDataComponent(null);
        }
        if (tier > 0) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, tier, true);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        }
        int required = xpForNextLevel(p.level);
        meta.setLore(java.util.List.of(
            color("&8A weapon bound to its owner."),
            color("&7Level: &e" + p.level),
            color("&7Kills: &c" + p.kills),
            color("&7XP: &b" + p.xp + "&7/&b" + required),
            color("&7Kill streak: &d" + p.streak),
            color("&7Damage bonus: &a+" + String.format(java.util.Locale.US, "%.1f",
                getDamageBonus(player.getUniqueId())) + "%"),
            color("&7Jett Coins: &6" + p.essence),
            color("&7Rift Edge: &b" + getEnchantLevel(player.getUniqueId(), "rift_edge")
                + " &8| &7Soulfire: &b" + getEnchantLevel(player.getUniqueId(), "soulfire")),
            color("&7Echo Burst: &b" + getEnchantLevel(player.getUniqueId(), "echo_burst")),
            color("&7Void Strike: &5" + getEnchantLevel(player.getUniqueId(), "void_strike")
                + " &8| &7Frostbite: &b" + getEnchantLevel(player.getUniqueId(), "frostbite")),
            color("&7Inferno: &6" + getEnchantLevel(player.getUniqueId(), "inferno")),
            color("&7Awakening: &b" + getAwakeningName(player.getUniqueId())),
            color("&7Relics: &d" + getRelicCount(player.getUniqueId()) + "&8/&d5"),
            color("&8Every kill strengthens the mace.")
        ));
        item.setItemMeta(meta);
    }

    private int xpForNextLevel(int level) {
        int base = plugin.getConfig().getInt("base-xp", 50);
        int perLevel = plugin.getConfig().getInt("xp-per-level", 8);
        return Math.max(1, base + Math.max(0, level - 1) * perLevel);
    }

    private void awardKill(Player killer, boolean trialEligible) {
        awardKill(killer, trialEligible, null);
    }

    private void awardKill(Player killer, boolean trialEligible, UUID victimId) {
        if (victimId != null) {
            String cooldownPath = "kill-farm-cooldowns." + killer.getUniqueId() + "." + victimId;
            long now = System.currentTimeMillis();
            long cooldown = Math.max(0L, plugin.getConfig().getLong("economy.kill-farm-cooldown-minutes", 5L)) * 60_000L;
            long lastKill = data.getLong(cooldownPath, 0L);
            if (cooldown > 0 && now - lastKill < cooldown) {
                killer.sendMessage(color("&cNo Jett Coins, XP or streak progress for repeatedly killing the same player. Try again in a few minutes."));
                return;
            }
            data.set(cooldownPath, now);
        }
        Progress p = getProgress(killer.getUniqueId());
        int previousKills = p.kills;
        p.kills++;
        p.streak++;
        p.essence += Math.max(0, plugin.getConfig().getInt("economy.coins-per-kill", 3));
        String achievement = achievementUnlocked(previousKills, p.kills);
        if (achievement != null) {
            showAchievement(killer, achievement);
        }
        int xpAward = Math.max(0, plugin.getConfig().getInt("xp-per-kill", 10))
            + getUpgradeLevel(killer.getUniqueId(), "harvest") * 2;
        p.xp += xpAward;
        if (trialEligible) updateTrials(killer, p);

        int streakReward = switch (p.streak) {
            case 3 -> 8; case 5 -> 15; case 10 -> 30; case 15 -> 45;
            case 20 -> 75; case 30 -> 125; case 50 -> 250;
            case 75 -> 400; case 100 -> 750; default -> 0;
        };
        if (streakReward > 0) {
            p.essence += streakReward;
            killer.sendTitle(color("&d&lJETT STREAK " + p.streak), color("&e+" + streakReward + " Jett Coins"), 3, 35, 10);
            killer.getWorld().spawnParticle(org.bukkit.Particle.CRIT, killer.getLocation().add(0, 1, 0), 30 + p.streak, 0.55, 0.8, 0.55, 0.2);
            killer.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, killer.getLocation().add(0, 1, 0), 18 + p.streak, 0.45, 0.7, 0.45, 0.07);
            killer.playSound(killer.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 0.8f + Math.min(1.0f, p.streak / 50f));
            Bukkit.broadcastMessage(color("&8[&6JETT SMP&8] &f" + killer.getName() + " &7is on a &d" + p.streak + " kill streak&7! &e+" + streakReward + " Jett Coins"));
        }

        boolean levelled = false;
        while (p.level < 100 && p.xp >= xpForNextLevel(p.level)) {
            p.xp -= xpForNextLevel(p.level);
            p.level++;
            p.upgradePoints++;
            levelled = true;
            int milestoneCoins = switch (p.level) { case 10 -> 100; case 25 -> 150; case 50 -> 250; case 75 -> 400; case 100 -> 750; default -> 0; };
            if (milestoneCoins > 0) {
                p.essence += milestoneCoins;
                killer.sendMessage(color("&8[&6MILESTONE&8] &aLevel " + p.level + " reward: &6+" + milestoneCoins + " Jett Coins&a!"));
            }
            if (p.level == 100) p.xp = 0;
            int tier = getAwakeningTier(killer.getUniqueId());
            if (tier > 0 && (p.level == 10 || p.level == 20 || p.level == 30 || p.level == 40 || p.level == 50)) {
                int relicIndex = tier - 1;
                String[] relics = {"Azure Heart", "Astral Compass", "Eclipse Sigil", "Celestial Core", "Sovereign Crown"};
                String relic = relics[Math.min(relicIndex, relics.length - 1)];
                killer.sendMessage(color("&8[&bRELIC ARCHIVE&8] &d✦ &fDiscovered: &b&l" + relic));
                killer.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, killer.getLocation().add(0, 1, 0), 65, 0.65, 0.9, 0.65, 0.1);
                killer.getWorld().spawnParticle(org.bukkit.Particle.END_ROD, killer.getLocation().add(0, 1, 0), 45, 0.55, 0.8, 0.55, 0.05);
                if (soundsEnabled(killer.getUniqueId())) killer.playSound(killer.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.4f);
            }
        }

        for (ItemStack item : killer.getInventory().getContents()) {
            if (isPlayersMace(item, killer.getUniqueId())) updateMace(item, killer);
        }

        if (notificationsEnabled(killer.getUniqueId())) {
            killer.sendActionBar(color("&b✦ +" + xpAward + " XP &8| &f" + p.xp + "&7/&f"
                + xpForNextLevel(p.level) + " XP &8| &c" + p.kills + " kills"));
        }
        if (levelled) {
            Runnable levelUpPopup = () -> {
                if (!killer.isOnline()) return;
                killer.sendTitle(color("&b&lLEVEL UP!"),
                    color("&fSoul Mace &bLevel " + p.level + " &8• &e+1 Upgrade Point"),
                    8, 45, 14);
                killer.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING,
                    killer.getLocation().add(0, 1.0, 0), 35, 0.55, 0.8, 0.55, 0.12);
                killer.getWorld().spawnParticle(org.bukkit.Particle.END_ROD,
                    killer.getLocation().add(0, 1.0, 0), 24, 0.45, 0.65, 0.45, 0.04);
                if (soundsEnabled(killer.getUniqueId())) {
                    killer.playSound(killer.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
                    killer.playSound(killer.getLocation(), org.bukkit.Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.5f);
                }
            };
            if (achievement != null) Bukkit.getScheduler().runTaskLater(plugin, levelUpPopup, 55L);
            else levelUpPopup.run();
        } else if (soundsEnabled(killer.getUniqueId())) {
            killer.playSound(killer.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.55f, 1.35f);
        }
        save();
    }

    private String achievementUnlocked(int previousKills, int currentKills) {
        int[] targets = {1, 10, 25, 50, 100, 250, 500, 1000};
        String[] names = {"First Blood", "Getting Started", "Rising Hunter", "Veteran",
            "Centurion", "Elite Hunter", "Legend", "Mythic"};
        for (int i = 0; i < targets.length; i++) {
            if (previousKills < targets[i] && currentKills >= targets[i]) return names[i];
        }
        return null;
    }

    private void showAchievement(Player player, String name) {
        player.sendTitle(color("&6&lACHIEVEMENT UNLOCKED!"),
            color("&f" + name + " &8• &bSoul Mace"), 5, 55, 12);
        player.sendMessage(color("&8[&bSOUL MACE&8] &6✦ &eAchievement unlocked: &f&l" + name));
        player.getWorld().spawnParticle(org.bukkit.Particle.FIREWORK,
            player.getLocation().add(0, 1.0, 0), 28, 0.55, 0.75, 0.55, 0.08);
        player.getWorld().spawnParticle(org.bukkit.Particle.END_ROD,
            player.getLocation().add(0, 1.0, 0), 18, 0.4, 0.55, 0.4, 0.03);
        if (soundsEnabled(player.getUniqueId())) {
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.75f, 1.45f);
        }
    }

    @EventHandler
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (event.getEntity() instanceof Player && killer != null && !killer.getUniqueId().equals(event.getEntity().getUniqueId())) {
            awardKill(killer, true, event.getEntity().getUniqueId());
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Progress p = getProgress(player.getUniqueId());
        p.streak = 0;
        Player killer = player.getKiller();
        int bounty = killer == null ? 0 : claimBounty(player.getUniqueId(), killer.getUniqueId());
        if (killer != null && bounty > 0) {
            addCoins(killer.getUniqueId(), bounty);
            killer.sendTitle(color("&6&lBOUNTY CLAIMED"), color("&e+" + bounty + " Jett Coins"), 5, 35, 10);
            killer.getWorld().spawnParticle(org.bukkit.Particle.FIREWORK, killer.getLocation().add(0, 1, 0), 45, 0.6, 0.8, 0.6, 0.08);
            killer.playSound(killer.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            Bukkit.broadcastMessage(color("&8[&6BOUNTY&8] &f" + killer.getName() + " &7claimed &f" + player.getName() + "&7's bounty: &e" + bounty + " Jett Coins&7!"));
        }
        event.getDrops().removeIf(item -> isPlayersMace(item, player.getUniqueId()));
        save();
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isPlayersMace(event.getItemDrop().getItemStack(), event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&cYour Soul Mace is bound to you. You cannot drop it."));
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (isSoulMace(event.getCurrentItem()) || isSoulMace(event.getCursor())) {
            Inventory top = event.getView().getTopInventory();
            boolean vanillaEnchanting = top instanceof AnvilInventory || top instanceof EnchantingInventory;
            if (!vanillaEnchanting && event.getClickedInventory() != null
                && event.getClickedInventory() != player.getInventory()) {
                event.setCancelled(true);
            }
            if (!vanillaEnchanting && event.isShiftClick() && isSoulMace(event.getCurrentItem())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !isSoulMace(event.getOldCursor())) return;
        Inventory top = event.getView().getTopInventory();
        if (top instanceof AnvilInventory || top instanceof EnchantingInventory) return;
        int topSize = top.getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) event.setCancelled(true);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack stack = event.getItem().getItemStack();
        if (isSoulMace(stack)) {
            String owner = stack.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
            if (!player.getUniqueId().toString().equals(owner)) event.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemDespawn(ItemDespawnEvent event) {
        if (isSoulMace(event.getEntity().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void onItemDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Item item && isSoulMace(item.getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void onTestMannequinHit(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        if (!isTestMannequin(event.getEntity())) return;
        event.setCancelled(true);
        if (!(event.getDamager() instanceof Player player)) return;

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isPlayersMace(hand, player.getUniqueId())) {
            hand = player.getInventory().getItemInOffHand();
        }
        if (!isPlayersMace(hand, player.getUniqueId())) {
            player.sendMessage(color("&bSoul Mace Test &8» &cHit the mannequin with your own Soul Mace."));
            return;
        }

        double damage = Math.max(0.1, event.getDamage());
        var pdc = event.getEntity().getPersistentDataContainer();
        double health = pdc.getOrDefault(mannequinHealthKey, PersistentDataType.DOUBLE, 100.0);
        health = Math.max(0.0, health - damage);

        player.sendMessage(color("&bSoul Mace Test &8» &fDamage: &b"
            + String.format(java.util.Locale.US, "%.2f", damage)
            + " &8| &fMannequin HP: &e"
            + String.format(java.util.Locale.US, "%.1f", health)
            + "&7/100 &8| &fBonus: &a+" + String.format(java.util.Locale.US, "%.1f",
                getDamageBonus(player.getUniqueId())) + "%"));

        if (health <= 0.0) {
            Location respawnAt = event.getEntity().getLocation().clone();
            event.getEntity().remove();
            awardKill(player, false);
            player.sendMessage(color("&bSoul Mace Test &8» &aMannequin defeated! &7A test kill was added to your permanent Soul Mace stats."));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (respawnAt.getWorld() != null) spawnTestMannequin(respawnAt);
            }, 40L);
        } else {
            pdc.set(mannequinHealthKey, PersistentDataType.DOUBLE, health);
            event.getEntity().setCustomName(color("&b&lSOUL MACE TEST MANNEQUIN &8[&a"
                + String.format(java.util.Locale.US, "%.1f", health) + "&7/100 HP&8]"));
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void protectTestMannequin(EntityDamageEvent event) {
        if (isTestMannequin(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler
    public void onMaceDamage(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isPlayersMace(hand, player.getUniqueId())) {
            hand = player.getInventory().getItemInOffHand();
        }
        if (!isPlayersMace(hand, player.getUniqueId())) return;

        double bonus = getDamageBonus(player.getUniqueId());
        event.setDamage(event.getDamage() * (1.0 + bonus / 100.0));
        int awakening = getAwakeningTier(player.getUniqueId());
        if (awakening > 0 && event.getEntity() instanceof org.bukkit.entity.LivingEntity target) {
            org.bukkit.Particle particle = awakening >= 4 ? org.bukkit.Particle.END_ROD
                : awakening >= 2 ? org.bukkit.Particle.ENCHANT : org.bukkit.Particle.SOUL;
            target.getWorld().spawnParticle(particle, target.getLocation().add(0, 1, 0),
                5 + awakening * 3, 0.22, 0.3, 0.22, 0.02);
            if (awakening == 5) target.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING,
                target.getLocation().add(0, 1, 0), 8, 0.25, 0.35, 0.25, 0.03);
        }
    }

    @EventHandler
    public void onSoulGuardDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        int guardLevel = getUpgradeLevel(player.getUniqueId(), "guard");
        if (guardLevel <= 0 || !hasPlayersMace(player)) return;
        double reduction = Math.min(0.50, guardLevel * 0.01);
        event.setDamage(event.getDamage() * (1.0 - reduction));
    }

    private boolean hasPlayersMace(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isPlayersMace(item, player.getUniqueId())) return true;
        }
        return false;
    }

    public void sendStats(Player player) {
        Progress p = getProgress(player.getUniqueId());
        player.sendMessage(color("&8&m------------------------------"));
        player.sendMessage(color("&6&lYOUR SOUL MACE"));
        player.sendMessage(color("&7Level: &e" + p.level));
        player.sendMessage(color("&7Kills: &c" + p.kills));
        player.sendMessage(color("&7XP: &b" + p.xp + "&7/&b" + xpForNextLevel(p.level)));
        player.sendMessage(color("&7Current streak: &d" + p.streak));
        player.sendMessage(color("&7Damage bonus: &a+" + String.format(java.util.Locale.US, "%.1f",
            getDamageBonus(player.getUniqueId())) + "%"));
        player.sendMessage(color("&8&m------------------------------"));
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    private static final class Progress {
        private int kills;
        private int xp;
        private int level;
        private int streak;
        private int upgradePoints;
        private int essence;
        private int prestige;

        private Progress(int kills, int xp, int level, int streak, int upgradePoints, int essence, int prestige) {
            this.kills = kills;
            this.xp = xp;
            this.level = Math.max(1, level);
            this.streak = streak;
            this.upgradePoints = Math.max(0, upgradePoints);
            this.essence = Math.max(0, essence);
            this.prestige = Math.max(0, prestige);
        }
    }
}
