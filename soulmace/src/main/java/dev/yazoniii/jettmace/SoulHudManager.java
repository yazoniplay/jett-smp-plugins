package dev.yazoniii.jettmace;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

public final class SoulHudManager implements Listener {
    private final JettMacePlugin plugin;
    private final MaceManager maces;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private int taskId = -1;
    private int frame = 0;

    public SoulHudManager(JettMacePlugin plugin, MaceManager maces) {
        this.plugin = plugin;
        this.maces = maces;
    }

    public void start() {
        long interval = Math.max(5L, plugin.getConfig().getLong("hud.update-interval-ticks", 10L));
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, () -> {
            frame++;
            for (Player player : Bukkit.getOnlinePlayers()) update(player);
        }, 1L, interval);
    }

    public void stop() {
        if (taskId != -1) Bukkit.getScheduler().cancelTask(taskId);
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) player.setScoreboard(manager.getMainScoreboard());
        }
        boards.clear();
    }

    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) update(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (event.getPlayer().isOnline()) update(event.getPlayer());
        }, 2L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        boards.remove(event.getPlayer().getUniqueId());
    }

    private void update(Player player) {
        UUID id = player.getUniqueId();
        Map<String, String> values = placeholders(player);
        boolean scoreboardEnabled = plugin.getConfig().getBoolean("hud.scoreboard.enabled", true);
        if (scoreboardEnabled) updateScoreboard(player, values);
        else if (boards.containsKey(id)) {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            if (manager != null) player.setScoreboard(manager.getMainScoreboard());
            boards.remove(id);
        }

        if (plugin.getConfig().getBoolean("hud.tablist.enabled", true)) {
            String header = renderList(plugin.getConfig().getStringList("hud.tablist.header"), values, true);
            String footer = renderList(plugin.getConfig().getStringList("hud.tablist.footer"), values, false);
            player.setPlayerListHeaderFooter(header, footer);
            String nameFormat = plugin.getConfig().getString("hud.tablist.player-name-format", "%rank_color%%player% &8• &b%level%");
            player.setPlayerListName(color(apply(nameFormat, values)));
        }
    }

    private void updateScoreboard(Player player, Map<String, String> values) {
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null) {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            if (manager == null) return;
            board = manager.getNewScoreboard();
            Objective objective = board.registerNewObjective("soulmace", "dummy", color("&b&lSOUL MACE"));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            boards.put(player.getUniqueId(), board);
            player.setScoreboard(board);
        }
        Objective objective = board.getObjective("soulmace");
        if (objective == null) return;
        String title = plugin.getConfig().getString("hud.scoreboard.title", "&b&l✦ JETT SMP");
        if (frame % 2 == 0) title = title.replace("&b", "&3");
        objective.setDisplayName(color(title));

        for (String entry : new ArrayList<>(board.getEntries())) board.resetScores(entry);
        List<String> lines = plugin.getConfig().getStringList("hud.scoreboard.lines");
        if (lines.isEmpty()) lines = List.of("&f%player%", "&7Level: &b%level%", "&7Kills: &c%kills%");
        int score = Math.min(15, lines.size());
        for (String raw : lines) {
            if (score <= 0) break;
            String rendered = apply(raw, values);
            if (rendered.length() > 40) rendered = rendered.substring(0, 40);
            String unique = color(rendered + ChatColor.values()[score % ChatColor.values().length]);
            objective.getScore(unique).setScore(score--);
        }
        if (player.getScoreboard() != board) player.setScoreboard(board);
    }

    private String renderList(List<String> lines, Map<String, String> values, boolean animate) {
        List<String> rendered = new ArrayList<>();
        for (String line : lines) rendered.add(color(apply(line, values)));
        String result = String.join("\n", rendered);
        if (animate && frame % 4 == 0) result = result.replace("✦", "❖");
        return result;
    }

    private Map<String, String> placeholders(Player player) {
        UUID id = player.getUniqueId();
        int kills = maces.getKills(id);
        int level = maces.getLevel(id);
        int xp = maces.getXp(id);
        int needed = maces.getXpRequired(level);
        String rank = kills >= 500 ? "MYTHIC" : kills >= 250 ? "ELITE" : kills >= 100 ? "VETERAN"
            : kills >= 50 ? "HUNTER" : kills >= 10 ? "ROOKIE" : "UNRANKED";
        String rankColor = kills >= 500 ? "&d&l" : kills >= 250 ? "&6&l" : kills >= 100 ? "&c&l"
            : kills >= 50 ? "&b&l" : kills >= 10 ? "&a" : "&7";
        int barFilled = needed <= 0 ? 0 : Math.min(10, (int) Math.floor((double) xp / needed * 10));
        String xpBar = "&b" + "▰".repeat(barFilled) + "&8" + "▱".repeat(10 - barFilled);
        Map<String, String> values = new HashMap<>();
        values.put("%player%", player.getName());
        values.put("%rank%", rank);
        values.put("%rank_color%", rankColor);
        values.put("%level%", String.valueOf(level));
        values.put("%kills%", String.valueOf(kills));
        values.put("%xp%", String.valueOf(xp));
        values.put("%xp_required%", String.valueOf(needed));
        values.put("%xp_bar%", xpBar);
        values.put("%streak%", String.valueOf(maces.getStreak(id)));
        values.put("%essence%", String.valueOf(maces.getCoins(id)));
        values.put("%coins%", String.valueOf(maces.getCoins(id)));
        values.put("%bounty%", String.valueOf(maces.getBounty(id)));
        values.put("%awakening%", maces.getAwakeningName(id));
        values.put("%relics%", maces.getRelicCount(id) + "/5");
        values.put("%daily_trial%", maces.getDailyTrialProgress(id) + "/" + maces.getDailyTrialTarget());
        values.put("%weekly_trial%", maces.getWeeklyTrialProgress(id) + "/" + maces.getWeeklyTrialTarget());
        return values;
    }

    private String apply(String text, Map<String, String> values) {
        String result = text;
        for (Map.Entry<String, String> entry : values.entrySet()) result = result.replace(entry.getKey(), entry.getValue());
        return result;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
