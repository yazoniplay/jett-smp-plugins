package dev.yazoniii.jettmace;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class JettMacePlugin extends JavaPlugin {
    private MaceManager maceManager;
    private MaceMenuManager menus;
    private SoulHudManager hud;
    private SoulEnchantManager enchants;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.maceManager = new MaceManager(this);
        this.enchants = new SoulEnchantManager(this, maceManager);
        this.menus = new MaceMenuManager(this, maceManager, enchants);
        this.hud = new SoulHudManager(this, maceManager);
        getServer().getPluginManager().registerEvents(maceManager, this);
        getServer().getPluginManager().registerEvents(menus, this);
        getServer().getPluginManager().registerEvents(enchants, this);
        getServer().getPluginManager().registerEvents(hud, this);
        hud.start();
        getLogger().info("JettMace enabled. Permanent mace progression and menus are ready.");
    }

    @Override
    public void onDisable() {
        if (hud != null) hud.stop();
        if (maceManager != null) maceManager.save();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("shop")) {
            enchants.openMainShop(player);
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("test")) {
            if (!player.hasPermission("jettmace.test")) {
                player.sendMessage(color("&cYou do not have permission to use Soul Mace testing tools."));
                return true;
            }
            if (args.length == 2 && args[1].equalsIgnoreCase("mannequin")) {
                maceManager.spawnTestMannequin(player.getLocation());
                player.sendMessage(color("&bSoul Mace &8» &aTest mannequin spawned. Hit it with your Soul Mace to measure damage."));
                return true;
            }
            if (args.length == 2 && args[1].equalsIgnoreCase("remove")) {
                int removed = maceManager.removeTestMannequins(player.getWorld());
                player.sendMessage(color("&bSoul Mace &8» &aRemoved " + removed + " test mannequin(s) from this world."));
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("give")) {
                Player target = getServer().getPlayerExact(args[2]);
                if (target == null) {
                    player.sendMessage(color("&cThat player is not online."));
                    return true;
                }
                if (maceManager.giveMace(target)) {
                    player.sendMessage(color("&bSoul Mace &8» &aGave a personal Soul Mace to &f" + target.getName() + "&a."));
                    target.sendMessage(color("&bSoul Mace &8» &aYou received your owner-bound Soul Mace from an admin."));
                } else {
                    player.sendMessage(color("&c" + target.getName() + " already has their Soul Mace or their inventory is full."));
                }
                return true;
            }
            player.sendMessage(color("&b&lSOUL MACE TEST TOOLS"));
            player.sendMessage(color("&7/soulmace test give <player> &8- &fGive a player their own Soul Mace"));
            player.sendMessage(color("&7/soulmace test mannequin &8- &fSpawn a damage test mannequin"));
            player.sendMessage(color("&7/soulmace test remove &8- &fRemove mannequins in this world"));
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("shop")) {
            enchants.openMainShop(player);
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("enchants")) {
            enchants.openShop(player);
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("jettmace.admin")) {
                player.sendMessage(color("&cYou do not have permission."));
                return true;
            }
            reloadConfig();
            if (hud != null) hud.refreshAll();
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
