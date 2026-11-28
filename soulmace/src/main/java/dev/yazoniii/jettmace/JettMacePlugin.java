package dev.yazoniii.jettmace;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class JettMacePlugin extends JavaPlugin {
    private MaceManager maceManager;
    private MaceMenuManager menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.maceManager = new MaceManager(this);
        this.menus = new MaceMenuManager(this, maceManager);
        getServer().getPluginManager().registerEvents(maceManager, this);
        getServer().getPluginManager().registerEvents(menus, this);
        getLogger().info("JettMace enabled. Permanent mace progression and menus are ready.");
    }

    @Override
    public void onDisable() {
        if (maceManager != null) maceManager.save();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("jettmace.admin")) {
                player.sendMessage(color("&cYou do not have permission."));
                return true;
            }
            reloadConfig();
            player.sendMessage(color("&aJettMace configuration reloaded."));
            return true;
        }
        menus.openMain(player);
        return true;
    }

    static String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
