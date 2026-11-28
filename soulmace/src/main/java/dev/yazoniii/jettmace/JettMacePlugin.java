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
            if (args.length >= 2 && args[1].equalsIgnoreCase("level")) {
                if (args.length != 3) { player.sendMessage(color("&cUsage: /soulmace test level <number>")); return true; }
                try { maceManager.testSetLevel(player, Integer.parseInt(args[2])); }
                catch (NumberFormatException ex) { player.sendMessage(color("&cLevel must be a whole number.")); }
                return true;
            }
            if (args.length >= 2 && args[1].equalsIgnoreCase("xp")) {
                if (args.length != 3) { player.sendMessage(color("&cUsage: /soulmace test xp <amount>")); return true; }
                try { maceManager.testAddXp(player, Integer.parseInt(args[2])); }
                catch (NumberFormatException ex) { player.sendMessage(color("&cXP must be a whole number.")); }
                return true;
            }
            if (args.length >= 2 && args[1].equalsIgnoreCase("essence")) {
                if (args.length != 3) { player.sendMessage(color("&cUsage: /soulmace test essence <amount>")); return true; }
                try {
                    int amount = Integer.parseInt(args[2]);
                    if (amount <= 0 || amount > 1000000) throw new NumberFormatException();
                    maceManager.addEssence(player.getUniqueId(), amount);
                    player.sendMessage(color("&8[&bSOUL MACE TEST&8] &aAdded &d" + amount + " Soul Essence&a."));
                } catch (NumberFormatException ex) { player.sendMessage(color("&cAmount must be between 1 and 1000000.")); }
                return true;
            }
            if (args.length >= 2 && args[1].equalsIgnoreCase("achievement")) {
                if (args.length != 3 || !maceManager.testAchievement(player, args.length == 3 ? args[2] : "")) {
                    player.sendMessage(color("&cUsage: /soulmace test achievement <first_blood|getting_started|rising_hunter|veteran|centurion|elite_hunter|legend|mythic>"));
                }
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("awakening")) {
                try { if (!maceManager.testAwakening(player, Integer.parseInt(args[2]))) player.sendMessage(color("&cAwakening tier must be 1-5.")); }
                catch (NumberFormatException ex) { player.sendMessage(color("&cAwakening tier must be 1-5.")); }
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("relic")) {
                try { if (!maceManager.testRelic(player, Integer.parseInt(args[2]))) player.sendMessage(color("&cRelic index must be 1-5.")); }
                catch (NumberFormatException ex) { player.sendMessage(color("&cRelic index must be 1-5.")); }
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("trial")) {
                if (args[2].equalsIgnoreCase("daily")) maceManager.testCompleteTrial(player, false);
                else if (args[2].equalsIgnoreCase("weekly")) maceManager.testCompleteTrial(player, true);
                else player.sendMessage(color("&cUsage: /soulmace test trial <daily|weekly>"));
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("enchant")) {
                if (!maceManager.testEnchant(player, args[2])) player.sendMessage(color("&cUnknown enchant or already at maximum rank. Use rift_edge, soulfire or echo_burst."));
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("streak")) {
                try { maceManager.testSetStreak(player, Integer.parseInt(args[2])); }
                catch (NumberFormatException ex) { player.sendMessage(color("&cStreak must be a whole number.")); }
                return true;
            }
            if (args.length == 4 && args[1].equalsIgnoreCase("upgrade")) {
                try {
                    if (!maceManager.testSetUpgrade(player, args[2], Integer.parseInt(args[3]))) {
                        player.sendMessage(color("&cUsage: /soulmace test upgrade <power|harvest|guard|momentum> <level>"));
                    }
                } catch (NumberFormatException ex) { player.sendMessage(color("&cUpgrade level must be a whole number.")); }
                return true;
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("visual")) {
                maceManager.testPreviewVisual(player, args[2]);
                return true;
            }
            if (args.length == 2 && args[1].equalsIgnoreCase("all")) {
                maceManager.runTestVisualSuite(player);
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
            player.sendMessage(color("&7/soulmace test level <number> &8- &fSet your level and preview level-up"));
            player.sendMessage(color("&7/soulmace test xp <amount> &8- &fAdd XP"));
            player.sendMessage(color("&7/soulmace test essence <amount> &8- &fAdd Soul Essence"));
            player.sendMessage(color("&7/soulmace test achievement <id> &8- &fPreview achievement unlocks"));
            player.sendMessage(color("&7/soulmace test awakening|relic <1-5> &8- &fPreview milestones"));
            player.sendMessage(color("&7/soulmace test trial <daily|weekly> &8- &fComplete a trial"));
            player.sendMessage(color("&7/soulmace test enchant <id> &8- &fApply a custom enchant"));
            player.sendMessage(color("&7/soulmace test streak <amount> &8- &fSet streak and preview"));
            player.sendMessage(color("&7/soulmace test upgrade <id> <level> &8- &fSet an upgrade"));
            player.sendMessage(color("&7/soulmace test visual <effect> &8- &fPreview a visual"));
            player.sendMessage(color("&7/soulmace test all &8- &fRun the visual test sequence"));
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
