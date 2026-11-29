package dev.yazoniii.jettmace;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class SoulEnchantManager implements Listener {
    private final JettMacePlugin plugin;
    private final MaceManager maces;
    private final Map<UUID, Long> echoCooldown = new HashMap<>();
    private final NamespacedKey customBookKey;

    private static final Map<String, List<ShopEntry>> CATEGORIES = Map.of(
        "food", List.of(
            new ShopEntry(Material.COOKED_BEEF, 8, 8, "&6Steak", "&7A reliable food supply."),
            new ShopEntry(Material.GOLDEN_CARROT, 12, 8, "&eGolden Carrots", "&7Premium food with strong saturation."),
            new ShopEntry(Material.GOLDEN_APPLE, 28, 2, "&6Golden Apple", "&7A clutch survival snack."),
            new ShopEntry(Material.ENCHANTED_GOLDEN_APPLE, 650, 1, "&6&lEnchanted Golden Apple", "&7An extremely rare survival item."),
            new ShopEntry(Material.BAKED_POTATO, 5, 16, "&6Baked Potatoes", "&7Simple food for long sessions."),
            new ShopEntry(Material.COOKED_CHICKEN, 7, 8, "&fCooked Chicken", "&7A quick food refill."),
            new ShopEntry(Material.COOKED_PORKCHOP, 8, 8, "&dCooked Porkchop", "&7A hearty meal."),
            new ShopEntry(Material.COOKED_MUTTON, 7, 8, "&fCooked Mutton", "&7A filling meal."),
            new ShopEntry(Material.COOKED_RABBIT, 9, 8, "&fCooked Rabbit", "&7A less common cooked meal."),
            new ShopEntry(Material.COOKED_COD, 6, 8, "&bCooked Cod", "&7Freshly cooked fish."),
            new ShopEntry(Material.COOKED_SALMON, 8, 8, "&bCooked Salmon", "&7A nutritious fish meal."),
            new ShopEntry(Material.BREAD, 5, 16, "&6Bread", "&7A classic food staple."),
            new ShopEntry(Material.PUMPKIN_PIE, 7, 8, "&6Pumpkin Pie", "&7A sweet slice."),
            new ShopEntry(Material.COOKIE, 4, 16, "&6Cookies", "&7A quick snack."),
            new ShopEntry(Material.CAKE, 18, 1, "&fCake", "&7A whole cake for sharing."),
            new ShopEntry(Material.MELON_SLICE, 3, 16, "&aMelon Slices", "&7A refreshing snack."),
            new ShopEntry(Material.SWEET_BERRIES, 4, 16, "&cSweet Berries", "&7A handful of berries."),
            new ShopEntry(Material.GLOW_BERRIES, 6, 16, "&6Glow Berries", "&7A glowing little snack."),
            new ShopEntry(Material.CARROT, 4, 16, "&6Carrots", "&7Fresh carrots."),
            new ShopEntry(Material.POTATO, 3, 16, "&ePotatoes", "&7Cook them or plant them."),
            new ShopEntry(Material.BEETROOT, 3, 16, "&cBeetroot", "&7Fresh beetroot."),
            new ShopEntry(Material.BEETROOT_SOUP, 8, 1, "&cBeetroot Soup", "&7A warm bowl of soup."),
            new ShopEntry(Material.MUSHROOM_STEW, 8, 1, "&6Mushroom Stew", "&7A filling bowl of stew."),
            new ShopEntry(Material.RABBIT_STEW, 12, 1, "&6Rabbit Stew", "&7A hearty stew."),
            new ShopEntry(Material.SUSPICIOUS_STEW, 14, 1, "&dSuspicious Stew", "&7A stew with a mysterious effect."),
            new ShopEntry(Material.DRIED_KELP, 3, 32, "&2Dried Kelp", "&7A compact snack."),
            new ShopEntry(Material.CHORUS_FRUIT, 12, 8, "&dChorus Fruit", "&7A strange teleporting fruit."),
            new ShopEntry(Material.POISONOUS_POTATO, 2, 8, "&aPoisonous Potato", "&7Probably do not eat this."),
            new ShopEntry(Material.ROTTEN_FLESH, 2, 16, "&7Rotten Flesh", "&7Not exactly gourmet."),
            new ShopEntry(Material.SPIDER_EYE, 5, 8, "&4Spider Eyes", "&7An ingredient for brewing.")
        ),
        "misc", List.of(
            new ShopEntry(Material.ENDER_PEARL, 14, 4, "&5Ender Pearls", "&7Quick repositioning."),
            new ShopEntry(Material.EXPERIENCE_BOTTLE, 10, 8, "&bBottle o' Enchanting", "&7A little extra experience."),
            new ShopEntry(Material.FIREWORK_ROCKET, 9, 8, "&cFirework Rockets", "&7Useful for elytra travel."),
            new ShopEntry(Material.NAME_TAG, 18, 1, "&eName Tag", "&7Give a mob a name."),
            new ShopEntry(Material.LEAD, 8, 2, "&fLead", "&7Move passive mobs around."),
            new ShopEntry(Material.SADDLE, 28, 1, "&6Saddle", "&7Ride horses and other mobs."),
            new ShopEntry(Material.ELYTRA, 1200, 1, "&bElytra", "&7Take to the skies."),
            new ShopEntry(Material.TOTEM_OF_UNDYING, 800, 1, "&eTotem of Undying", "&7A powerful emergency save."),
            new ShopEntry(Material.SHULKER_BOX, 85, 1, "&dShulker Box", "&7Portable storage."),
            new ShopEntry(Material.ENDER_CHEST, 55, 1, "&5Ender Chest", "&7Access your personal storage."),
            new ShopEntry(Material.BUNDLE, 20, 1, "&6Bundle", "&7Keep small items together."),
            new ShopEntry(Material.COMPASS, 8, 1, "&fCompass", "&7Find your way."),
            new ShopEntry(Material.RECOVERY_COMPASS, 45, 1, "&bRecovery Compass", "&7Track your last death location."),
            new ShopEntry(Material.CLOCK, 8, 1, "&eClock", "&7Keep track of the day."),
            new ShopEntry(Material.SPYGLASS, 16, 1, "&bSpyglass", "&7See distant details."),
            new ShopEntry(Material.MAP, 12, 1, "&fEmpty Map", "&7Map the world around you."),
            new ShopEntry(Material.WRITABLE_BOOK, 12, 1, "&fBook and Quill", "&7Write down your plans."),
            new ShopEntry(Material.BOOK, 5, 8, "&fBooks", "&7Useful for enchanting."),
            new ShopEntry(Material.ITEM_FRAME, 8, 4, "&6Item Frames", "&7Display your favourite items."),
            new ShopEntry(Material.GLOW_ITEM_FRAME, 14, 2, "&eGlow Item Frames", "&7Make displays stand out."),
            new ShopEntry(Material.PAINTING, 8, 4, "&6Paintings", "&7Decorate your base."),
            new ShopEntry(Material.ARMOR_STAND, 12, 2, "&fArmor Stands", "&7Display your gear."),
            new ShopEntry(Material.FLOWER_POT, 5, 4, "&6Flower Pots", "&7Small decorative details."),
            new ShopEntry(Material.SHEARS, 12, 1, "&fShears", "&7Collect leaves and wool."),
            new ShopEntry(Material.BUCKET, 10, 1, "&fBucket", "&7Carry liquids and fish."),
            new ShopEntry(Material.WATER_BUCKET, 18, 1, "&bWater Bucket", "&7A useful travel tool."),
            new ShopEntry(Material.LAVA_BUCKET, 22, 1, "&6Lava Bucket", "&7A hot utility item."),
            new ShopEntry(Material.MILK_BUCKET, 14, 1, "&fMilk Bucket", "&7Clear status effects."),
            new ShopEntry(Material.SNOWBALL, 3, 16, "&fSnowballs", "&7A chilly throwable."),
            new ShopEntry(Material.EGG, 3, 16, "&fEggs", "&7A simple throwable item."),
            new ShopEntry(Material.SNOW, 5, 8, "&fSnow", "&7A snow block."),
            new ShopEntry(Material.SLIME_BALL, 12, 4, "&aSlimeballs", "&7A sticky crafting ingredient."),
            new ShopEntry(Material.MAGMA_CREAM, 14, 4, "&6Magma Cream", "&7A brewing ingredient."),
            new ShopEntry(Material.GHAST_TEAR, 25, 2, "&fGhast Tears", "&7A rare brewing ingredient."),
            new ShopEntry(Material.PHANTOM_MEMBRANE, 18, 2, "&7Phantom Membranes", "&7Repair elytra or brew potions."),
            new ShopEntry(Material.PRISMARINE_SHARD, 8, 8, "&bPrismarine Shards", "&7An ocean monument material."),
            new ShopEntry(Material.PRISMARINE_CRYSTALS, 12, 8, "&bPrismarine Crystals", "&7A luminous crafting material.")
        ),
        "mace", List.of(
            new ShopEntry(Material.MACE, 260, 1, "&b&lMace", "&7The ultimate heavy weapon."),
            new ShopEntry(Material.WIND_CHARGE, 12, 8, "&bWind Charges", "&7Movement and mace-tech utility."),
            new ShopEntry(Material.BREEZE_ROD, 24, 2, "&3Breeze Rods", "&7A key mace-crafting ingredient."),
            new ShopEntry(Material.HEAVY_CORE, 180, 1, "&8Heavy Core", "&7A rare mace component."),
            new ShopEntry(Material.TRIAL_KEY, 35, 1, "&eTrial Key", "&7Unlock a trial vault."),
            new ShopEntry(Material.OMINOUS_TRIAL_KEY, 85, 1, "&5Ominous Trial Key", "&7A key to an ominous trial."),
            new ShopEntry(Material.BREEZE_SPAWN_EGG, 90, 1, "&bBreeze Spawn Egg", "&7A rare breeze egg."),
            new ShopEntry(Material.OMINOUS_BOTTLE, 55, 1, "&5Ominous Bottle", "&7Begin an ominous trial."),
            new ShopEntry(Material.WIND_CHARGE, 12, 16, "&bWind Charge Bundle", "&7Extra wind charges for chaining jumps."),
            new ShopEntry(Material.IRON_BLOCK, 35, 4, "&fIron Blocks", "&7A mace crafting resource."),
            new ShopEntry(Material.COPPER_BLOCK, 14, 8, "&6Copper Blocks", "&7A useful building and crafting material."),
            new ShopEntry(Material.ANVIL, 45, 1, "&8Anvil", "&7Repair and combine equipment."),
            new ShopEntry(Material.GRINDSTONE, 18, 1, "&7Grindstone", "&7Remove enchantments."),
            new ShopEntry(Material.SMITHING_TABLE, 22, 1, "&6Smithing Table", "&7Upgrade equipment."),
            new ShopEntry(Material.ENCHANTING_TABLE, 65, 1, "&5Enchanting Table", "&7Enchant your gear.")
        ),
        "blocks", createBlockEntries(),
        "combat", List.of(
            new ShopEntry(Material.SHIELD, 22, 1, "&fShield", "&7A defensive off-hand option."),
            new ShopEntry(Material.ARROW, 5, 16, "&7Arrows", "&7Ammunition for ranged weapons."),
            new ShopEntry(Material.CROSSBOW, 35, 1, "&6Crossbow", "&7A ranged combat tool."),
            new ShopEntry(Material.TRIDENT, 95, 1, "&bTrident", "&7A rare multi-purpose weapon."),
            new ShopEntry(Material.BOW, 28, 1, "&6Bow", "&7A reliable ranged weapon."),
            new ShopEntry(Material.SPECTRAL_ARROW, 12, 8, "&eSpectral Arrows", "&7Reveal targets."),
            new ShopEntry(Material.TIPPED_ARROW, 18, 8, "&dTipped Arrows", "&7Arrows with potion effects."),
            new ShopEntry(Material.IRON_SWORD, 22, 1, "&fIron Sword", "&7A dependable sword."),
            new ShopEntry(Material.DIAMOND_SWORD, 180, 1, "&bDiamond Sword", "&7A powerful blade."),
            new ShopEntry(Material.NETHERITE_SWORD, 550, 1, "&5Netherite Sword", "&7Top-tier sword material."),
            new ShopEntry(Material.IRON_CHESTPLATE, 30, 1, "&fIron Chestplate", "&7Solid chest protection."),
            new ShopEntry(Material.DIAMOND_CHESTPLATE, 240, 1, "&bDiamond Chestplate", "&7Strong chest protection."),
            new ShopEntry(Material.NETHERITE_CHESTPLATE, 700, 1, "&5Netherite Chestplate", "&7Top-tier chest protection."),
            new ShopEntry(Material.IRON_HELMET, 18, 1, "&fIron Helmet", "&7Basic head protection."),
            new ShopEntry(Material.DIAMOND_HELMET, 65, 1, "&bDiamond Helmet", "&7Strong head protection."),
            new ShopEntry(Material.NETHERITE_HELMET, 180, 1, "&5Netherite Helmet", "&7Top-tier head protection."),
            new ShopEntry(Material.IRON_LEGGINGS, 26, 1, "&fIron Leggings", "&7Basic leg protection."),
            new ShopEntry(Material.DIAMOND_LEGGINGS, 90, 1, "&bDiamond Leggings", "&7Strong leg protection."),
            new ShopEntry(Material.IRON_BOOTS, 16, 1, "&fIron Boots", "&7Basic foot protection."),
            new ShopEntry(Material.DIAMOND_BOOTS, 58, 1, "&bDiamond Boots", "&7Strong foot protection.")
        ),
        "tools", List.of(
            new ShopEntry(Material.IRON_PICKAXE, 24, 1, "&fIron Pickaxe", "&7Reliable mining tool."),
            new ShopEntry(Material.IRON_AXE, 22, 1, "&fIron Axe", "&7A sturdy utility tool."),
            new ShopEntry(Material.IRON_SHOVEL, 14, 1, "&fIron Shovel", "&7For clearing terrain."),
            new ShopEntry(Material.DIAMOND_PICKAXE, 85, 1, "&bDiamond Pickaxe", "&7Fast and durable mining."),
            new ShopEntry(Material.DIAMOND_AXE, 78, 1, "&bDiamond Axe", "&7A powerful utility tool."),
            new ShopEntry(Material.DIAMOND_SHOVEL, 45, 1, "&bDiamond Shovel", "&7A fast shovel."),
            new ShopEntry(Material.NETHERITE_PICKAXE, 220, 1, "&5Netherite Pickaxe", "&7Top-tier mining tool."),
            new ShopEntry(Material.NETHERITE_AXE, 200, 1, "&5Netherite Axe", "&7Top-tier utility tool."),
            new ShopEntry(Material.NETHERITE_SHOVEL, 150, 1, "&5Netherite Shovel", "&7Top-tier shovel."),
            new ShopEntry(Material.IRON_HOE, 16, 1, "&fIron Hoe", "&7A farming tool."),
            new ShopEntry(Material.DIAMOND_HOE, 55, 1, "&bDiamond Hoe", "&7A durable farming tool."),
            new ShopEntry(Material.NETHERITE_HOE, 140, 1, "&5Netherite Hoe", "&7Top-tier farming tool."),
            new ShopEntry(Material.FISHING_ROD, 18, 1, "&bFishing Rod", "&7Catch fish and pull targets."),
            new ShopEntry(Material.FLINT_AND_STEEL, 14, 1, "&6Flint and Steel", "&7Light portals and campfires."),
            new ShopEntry(Material.CARROT_ON_A_STICK, 16, 1, "&6Carrot on a Stick", "&7Steer a pig."),
            new ShopEntry(Material.WARPED_FUNGUS_ON_A_STICK, 16, 1, "&3Warped Fungus on a Stick", "&7Steer a strider."),
            new ShopEntry(Material.BRUSH, 22, 1, "&6Brush", "&7Uncover suspicious blocks."),
            new ShopEntry(Material.CLOCK, 8, 1, "&eClock", "&7Track the day."),
            new ShopEntry(Material.SHEARS, 12, 1, "&fShears", "&7Collect wool and leaves."),
            new ShopEntry(Material.TURTLE_HELMET, 45, 1, "&aTurtle Shell", "&7A unique helmet.")
        )
    );

    private static List<ShopEntry> createBlockEntries() {
        Set<String> excluded = Set.of(
            "AIR", "CAVE_AIR", "VOID_AIR", "BEDROCK", "BARRIER", "STRUCTURE_BLOCK",
            "STRUCTURE_VOID", "JIGSAW", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK",
            "REPEATING_COMMAND_BLOCK", "SPAWNER", "TRIAL_SPAWNER", "VAULT",
            "END_PORTAL", "END_PORTAL_FRAME", "END_GATEWAY", "MOVING_PISTON", "PISTON_HEAD", "LIGHT",
            "REINFORCED_DEEPSLATE", "DEBUG_STICK"
        );
        return java.util.Arrays.stream(Material.values())
            .filter(Material::isBlock)
            .filter(Material::isItem)
            .filter(material -> !excluded.contains(material.name()))
            .sorted(java.util.Comparator.comparing(Material::name))
            .map(material -> {
                String raw = material.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
                String display = java.util.Arrays.stream(raw.split(" "))
                    .map(word -> word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1))
                    .collect(java.util.stream.Collectors.joining(" "));
                int price = blockPrice(material.name());
                int amount = material.getMaxStackSize() >= 64 ? 16 : Math.max(1, material.getMaxStackSize());
                return new ShopEntry(material, price, amount, "&f" + display, "&7Building block from the Minecraft block catalogue.");
            }).toList();
    }

    private static int blockPrice(String name) {
        if (name.contains("NETHERITE") || name.contains("ANCIENT_DEBRIS") || name.contains("DIAMOND_BLOCK")) return 36;
        if (name.contains("EMERALD_BLOCK") || name.contains("GOLD_BLOCK") || name.contains("BEACON")) return 32;
        if (name.contains("OBSIDIAN") || name.contains("CRYING_OBSIDIAN") || name.contains("END_STONE") || name.contains("PURPUR")) return 18;
        if (name.contains("COPPER") || name.contains("AMETHYST") || name.contains("QUARTZ") || name.contains("PRISMARINE")) return 12;
        if (name.contains("GLASS") || name.contains("TERRACOTTA") || name.contains("CONCRETE") || name.contains("WOOL")) return 8;
        if (name.contains("LOG") || name.contains("WOOD") || name.contains("PLANKS") || name.contains("STEM") || name.contains("HYPHAE")) return 6;
        if (name.contains("ORE")) return 22;
        return 3;
    }

    public SoulEnchantManager(JettMacePlugin plugin, MaceManager maces) {
        this.plugin = plugin;
        this.maces = maces;
        this.customBookKey = new NamespacedKey(plugin, "soul_enchant_book");
    }

    public void openMainShop(Player player) {
        Inventory inv = Bukkit.createInventory(new MainShopHolder(), 54, color("&0✦ JETT SMP &8| &bMarketplace"));
        fillFrame(inv);
        inv.setItem(4, item(Material.NETHER_STAR, "&b&lJETT MARKETPLACE",
            "&7Browse the server's shops and supplies.",
            "&7Your balance: &d" + maces.getCoins(player.getUniqueId()) + " Jett Coins",
            "&8Earn Jett Coins through player kills."));
        inv.setItem(19, categoryItem(Material.COOKED_BEEF, "&6&lFood Shop", "food", "&7Food, golden carrots and survival supplies."));
        inv.setItem(21, categoryItem(Material.ENDER_PEARL, "&5&lMiscellaneous", "misc", "&7Utility items and useful consumables."));
        inv.setItem(23, categoryItem(Material.HEAVY_CORE, "&b&lMace Shop", "mace", "&7Wind charges, breeze rods and mace materials."));
        inv.setItem(25, categoryItem(Material.BRICKS, "&6&lBlocks Shop", "blocks", "&7Building blocks and decorative materials."));
        inv.setItem(28, categoryItem(Material.SHIELD, "&c&lCombat Shop", "combat", "&7Weapons and combat supplies."));
        inv.setItem(30, categoryItem(Material.DIAMOND_PICKAXE, "&a&lTools Shop", "tools", "&7Mining and utility equipment."));
        inv.setItem(32, item(Material.ENCHANTED_BOOK, "&d&lSoul Enchant Shop",
            "&7Permanent custom Soul Mace enchantments.",
            "&7Current Jett Coins: &d" + maces.getCoins(player.getUniqueId()),
            "&eClick to open the enchant forge."));
        inv.setItem(49, item(Material.AMETHYST_SHARD, "&d&lSOUL ESSENCE",
            "&f" + maces.getCoins(player.getUniqueId()) + " available",
            "&7The marketplace currency.", "&8Earn 3 Jett Coins per player kill."));
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.75f, 1.25f);
    }

    private ItemStack categoryItem(Material material, String name, String category, String description) {
        return item(material, name, description, "&8Category: &b" + category.toUpperCase(), "&eClick to browse");
    }

    private void openCategory(Player player, String category) { openCategory(player, category, 0); }

    private void openCategory(Player player, String category, int page) {
        List<ShopEntry> entries = CATEGORIES.get(category);
        if (entries == null) return;
        int pageSize = 14;
        int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        int safePage = Math.max(0, Math.min(page, pages - 1));
        Inventory inv = Bukkit.createInventory(new CategoryHolder(category, safePage), 54,
            color("&0Marketplace &8| " + categoryTitle(category)));
        fillFrame(inv);
        inv.setItem(4, item(Material.NETHER_STAR, "&b&l" + categoryTitle(category).toUpperCase(),
            "&7Spend Jett Coins on server supplies.",
            "&7Balance: &d" + maces.getCoins(player.getUniqueId()),
            "&7Page: &f" + (safePage + 1) + "&7/&f" + pages,
            "&8Click an item to purchase it."));
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        int first = safePage * pageSize;
        for (int i = first; i < Math.min(first + pageSize, entries.size()); i++) {
            ShopEntry entry = entries.get(i);
            inv.setItem(slots[i - first], item(entry.material(), entry.name(), entry.description(),
                "&7Quantity: &f" + entry.amount(), "&7Price: &d" + entry.price() + " Jett Coins",
                maces.getCoins(player.getUniqueId()) >= entry.price() ? "&aClick to purchase" : "&cNot enough Jett Coins"));
        }
        inv.setItem(49, item(Material.AMETHYST_SHARD, "&dBalance: &f" + maces.getCoins(player.getUniqueId()),
            "&7Jett Coins available."));
        inv.setItem(45, item(Material.ARROW, "&b&lBack to Marketplace", "&7Return to all categories."));
        if (safePage > 0) inv.setItem(46, item(Material.SPECTRAL_ARROW, "&b&lPrevious Page", "&7Go to page " + safePage + "."));
        if (safePage < pages - 1) inv.setItem(53, item(Material.ARROW, "&b&lNext Page", "&7Go to page " + (safePage + 2) + "."));
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    public void openShop(Player player) {
        Inventory inv = Bukkit.createInventory(new EnchantShopHolder(), 45, color("&0Marketplace &8| &dSoul Enchants"));
        ItemStack pane = item(Material.BLUE_STAINED_GLASS_PANE, " ");
        for (int slot = 0; slot < 45; slot++) {
            if (slot < 9 || slot >= 36 || slot % 9 == 0 || slot % 9 == 8) inv.setItem(slot, pane);
        }
        UUID id = player.getUniqueId();
        inv.setItem(4, item(Material.NETHER_STAR, "&d&lSOUL ENCHANT FORGE",
            "&7Buy ability books and apply them to your Soul Mace.",
            "&7Your balance: &d" + maces.getCoins(id) + " Jett Coins",
            "&8Earn 3 Jett Coins per player kill."));
        addEnchant(inv, id, 10, "rift_edge", Material.DIAMOND_SWORD, "&b&lRift Edge",
            "&7+2.5% mace damage per rank.", "Always active while holding your Soul Mace.");
        addEnchant(inv, id, 12, "soulfire", Material.BLAZE_POWDER, "&c&lSoulfire",
            "&7Ignites targets and adds bonus hit damage.", "Fire damage + burst damage.");
        addEnchant(inv, id, 14, "echo_burst", Material.ECHO_SHARD, "&d&lEcho Burst",
            "&7Sonic burst with real bonus damage.", "Powerful proc with an 8s cooldown.");
        addEnchant(inv, id, 19, "void_strike", Material.CRYING_OBSIDIAN, "&5&lVoid Strike",
            "&7Chance to deal a heavy void burst.", "Bonus damage scales with rank.");
        addEnchant(inv, id, 21, "frostbite", Material.BLUE_ICE, "&b&lFrostbite",
            "&7Bonus damage and briefly slows targets.", "Control your opponent's movement.");
        addEnchant(inv, id, 23, "inferno", Material.FIRE_CHARGE, "&6&lInferno",
            "&7Adds burst damage and ignites targets.", "A high-pressure damage enchant.");
        inv.setItem(31, item(Material.AMETHYST_SHARD, "&dJett Coins",
            "&f" + maces.getCoins(id) + " available",
            "&7Earn 3 from each player kill.", "&7Purchases persist through restarts."));
        inv.setItem(40, item(Material.ARROW, "&b&lBack to Marketplace", "&7Return to all shop categories."));
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.4f);
    }

    private void addEnchant(Inventory inv, UUID id, int slot, String key, Material icon, String name,
                            String effect, String flavour) {
        int level = maces.getEnchantLevel(id, key);
        int cost = maces.getEnchantCost(id, key);
        boolean maxed = level >= 3;
        boolean canBuy = !maxed && maces.getCoins(id) >= cost;
        inv.setItem(slot, item(maxed ? Material.NETHER_STAR : canBuy ? icon : Material.GRAY_DYE,
            name, "&7Current rank: &d" + level + "&8/&d3", effect, "&8" + flavour,
            maxed ? "&aMAX RANK" : "&7Ability book: &6" + cost + " Jett Coins",
            canBuy ? "&eClick to buy the book" : maxed ? "&aFully unlocked" : "&cNot enough Jett Coins"));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onShopClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof MainShopHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.45f, 1.15f);
            switch (event.getRawSlot()) {
                case 19 -> openCategory(player, "food");
                case 21 -> openCategory(player, "misc");
                case 23 -> openCategory(player, "mace");
                case 25 -> openCategory(player, "blocks");
                case 28 -> openCategory(player, "combat");
                case 30 -> openCategory(player, "tools");
                case 32 -> openShop(player);
                default -> { }
            }
            return;
        }
        if (top.getHolder() instanceof CategoryHolder holder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.45f, 1.15f);
            if (event.getRawSlot() == 45) {
                openMainShop(player);
                return;
            }
            if (event.getRawSlot() == 46 && holder.page() > 0) {
                openCategory(player, holder.category(), holder.page() - 1);
                return;
            }
            List<ShopEntry> entries = CATEGORIES.get(holder.category());
            int pageSize = 14;
            int pages = entries == null ? 1 : Math.max(1, (entries.size() + pageSize - 1) / pageSize);
            if (event.getRawSlot() == 53 && holder.page() < pages - 1) {
                openCategory(player, holder.category(), holder.page() + 1);
                return;
            }
            if (entries == null) return;
            int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
            int first = holder.page() * pageSize;
            for (int i = first; i < Math.min(first + pageSize, entries.size()); i++) {
                if (slots[i - first] != event.getRawSlot()) continue;
                purchaseEntry(player, entries.get(i), holder.category().equals("blocks"));
                openCategory(player, holder.category(), holder.page());
                return;
            }
            return;
        }
        if (top.getHolder() instanceof EnchantShopHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.2f);
            String enchant = switch (event.getRawSlot()) {
                case 10 -> "rift_edge";
                case 12 -> "soulfire";
                case 14 -> "echo_burst";
                case 19 -> "void_strike";
                case 21 -> "frostbite";
                case 23 -> "inferno";
                default -> "";
            };
            if (event.getRawSlot() == 40) { openMainShop(player); return; }
            if (enchant.isEmpty()) return;
            if (purchaseAbilityBook(player, enchant)) {
                player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.9f, 1.25f);
                player.sendMessage(color("&8[&dSOUL FORGE&8] &aAbility book purchased. Hold your Soul Mace and use the book."));
                player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0),
                    35, 0.5, 0.7, 0.5, 0.6);
            } else {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
                player.sendMessage(color("&8[&dSOUL FORGE&8] &cNot enough Jett Coins, inventory space, or this enchant is maxed."));
            }
            openShop(player);
        }
    }

    private void purchaseEntry(Player player, ShopEntry entry, boolean blockCategory) {
        if (blockCategory && (!entry.material().isBlock() || !entry.material().isItem()
            || entry.material() == Material.END_PORTAL_FRAME)) {
            player.sendMessage(color("&cThat listing is not a permitted building block."));
            return;
        }
        UUID id = player.getUniqueId();
        ItemStack reward = new ItemStack(entry.material(), entry.amount());
        Inventory preview = Bukkit.createInventory(null, 36);
        preview.setContents(player.getInventory().getStorageContents());
        if (!preview.addItem(reward.clone()).isEmpty()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
            player.sendMessage(color("&cYour inventory does not have enough room."));
            return;
        }
        if (!maces.spendCoins(id, entry.price())) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
            player.sendMessage(color("&cNot enough Jett Coins."));
            return;
        }
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(reward);
        if (!overflow.isEmpty()) {
            maces.addCoins(id, entry.price());
            player.sendMessage(color("&cPurchase cancelled because your inventory became full."));
            return;
        }
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.35f);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0),
            12, 0.35, 0.5, 0.35, 0.02);
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0),
            18, 0.35, 0.5, 0.35, 0.45);
        player.sendTitle(color("&b&lPURCHASE COMPLETE"), color("&f" + entry.amount() + "x "
            + entry.material().name().toLowerCase().replace('_', ' ')), 3, 22, 8);
        player.sendMessage(color("&8[&bJETT MARKET&8] &aPurchased &f" + entry.amount() + "x "
            + entry.material().name().toLowerCase().replace('_', ' ') + " &afor &d" + entry.price() + " Jett Coins&a."));
    }

    private boolean purchaseAbilityBook(Player player, String enchant) {
        UUID id = player.getUniqueId();
        int level = maces.getEnchantLevel(id, enchant);
        if (level >= 3) return false;
        int cost = maces.getEnchantCost(id, enchant);
        if (maces.getCoins(id) < cost) return false;
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = book.getItemMeta();
        String display = switch (enchant) {
            case "rift_edge" -> "&b&lRift Edge Ability Book";
            case "soulfire" -> "&c&lSoulfire Ability Book";
            case "echo_burst" -> "&d&lEcho Burst Ability Book";
            case "void_strike" -> "&5&lVoid Strike Ability Book";
            case "frostbite" -> "&b&lFrostbite Ability Book";
            case "inferno" -> "&6&lInferno Ability Book";
            default -> "&dUnknown Ability Book";
        };
        meta.setDisplayName(color(display));
        meta.setLore(List.of(
            color("&8Soul Mace ability tome"),
            color("&7Target: &bYour owner-bound Soul Mace"),
            color("&7Current rank: &d" + level + "&8/&d3"),
            color("&7New rank: &d" + (level + 1)),
            color("&eHold your Soul Mace in the other hand"),
            color("&eand right-click to apply.")
        ));
        meta.getPersistentDataContainer().set(customBookKey, PersistentDataType.STRING, enchant);
        book.setItemMeta(meta);
        Inventory preview = Bukkit.createInventory(null, 36);
        preview.setContents(player.getInventory().getStorageContents());
        if (!preview.addItem(book.clone()).isEmpty() || !maces.spendCoins(id, cost)) return false;
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(book);
        if (!overflow.isEmpty()) {
            maces.addCoins(id, cost);
            return false;
        }
        player.sendMessage(color("&8[&dSOUL FORGE&8] &aPurchased " + ChatColor.stripColor(color(display))
            + " &afor &d" + cost + " Jett Coins&a."));
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAbilityBookUse(PlayerInteractEvent event) {
        if (event.getHand() == null || (event.getAction() != Action.RIGHT_CLICK_AIR
            && event.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        Player player = event.getPlayer();
        ItemStack book = player.getInventory().getItem(event.getHand());
        if (book == null || book.getType() != Material.ENCHANTED_BOOK || !book.hasItemMeta()) return;
        String enchant = book.getItemMeta().getPersistentDataContainer()
            .get(customBookKey, PersistentDataType.STRING);
        if (enchant == null) return;
        EquipmentSlot otherHand = event.getHand() == EquipmentSlot.HAND
            ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        ItemStack mace = player.getInventory().getItem(otherHand);
        if (!maces.isPlayersMaceItem(mace, player.getUniqueId())) {
            player.sendMessage(color("&cHold your own Soul Mace in your other hand to apply this ability book."));
            return;
        }
        event.setCancelled(true);
        if (!maces.applyCustomEnchant(player.getUniqueId(), enchant)) {
            player.sendMessage(color("&cThat ability is already at maximum rank."));
            return;
        }
        if (book.getAmount() <= 1) player.getInventory().setItem(event.getHand(), null);
        else book.setAmount(book.getAmount() - 1);
        maces.refreshMace(player);
        player.sendTitle(color("&b&lABILITY AWAKENED"), color("&f" + enchant.replace('_', ' ').toUpperCase()
            + " &8• &dRank " + maces.getEnchantLevel(player.getUniqueId(), enchant)), 5, 35, 10);
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0),
            42, 0.55, 0.8, 0.55, 0.08);
        player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0),
            55, 0.65, 0.9, 0.65, 0.9);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0),
            24, 0.45, 0.7, 0.45, 0.03);
        player.getWorld().playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.2f);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.6f);
        player.sendMessage(color("&8[&dSOUL FORGE&8] &aYour Soul Mace awakened with a new ability."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMaceEnchantHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!maces.isPlayersMaceItem(hand, player.getUniqueId())) hand = player.getInventory().getItemInOffHand();
        if (!maces.isPlayersMaceItem(hand, player.getUniqueId())) return;

        int fire = maces.getEnchantLevel(player.getUniqueId(), "soulfire");
        int inferno = maces.getEnchantLevel(player.getUniqueId(), "inferno");
        int voidStrike = maces.getEnchantLevel(player.getUniqueId(), "void_strike");
        int frost = maces.getEnchantLevel(player.getUniqueId(), "frostbite");
        int echo = maces.getEnchantLevel(player.getUniqueId(), "echo_burst");
        long now = System.currentTimeMillis();
        boolean echoReady = now >= echoCooldown.getOrDefault(player.getUniqueId(), 0L);

        // Only one offensive proc can activate per hit. This prevents six max-rank
        // enchants from stacking into an unavoidable one-shot combo.
        double fireChance = fire * 0.05;
        double infernoChance = inferno * 0.05;
        double voidChance = voidStrike * 0.06;
        double frostChance = frost * 0.07;
        double echoChance = echoReady ? echo * 0.05 : 0.0;
        double roll = Math.random();
        double cursor = fireChance;

        if (fire > 0 && roll < cursor) {
            double bonus = 0.7 * fire;
            event.setDamage(event.getDamage() + bonus);
            target.setFireTicks(Math.max(target.getFireTicks(), 30 * fire));
            target.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, target.getLocation().add(0, 1, 0), 18 + fire * 5, 0.3, 0.45, 0.3, 0.02);
            target.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, target.getLocation().add(0, 1, 0), 12 + fire * 4, 0.3, 0.4, 0.3, 0.06);
            target.getWorld().playSound(target.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.7f, 1.25f);
            player.sendActionBar(color("&c✦ SOULFIRE &f+" + String.format(java.util.Locale.US, "%.1f", bonus) + " damage"));
            return;
        }
        cursor += infernoChance;
        if (inferno > 0 && roll < cursor) {
            double bonus = 1.0 * inferno;
            event.setDamage(event.getDamage() + bonus);
            target.setFireTicks(Math.max(target.getFireTicks(), 40 * inferno));
            target.getWorld().spawnParticle(Particle.FLAME, target.getLocation().add(0, 1, 0), 24 + inferno * 7, 0.35, 0.5, 0.35, 0.04);
            target.getWorld().spawnParticle(Particle.LAVA, target.getLocation().add(0, 1, 0), 8 + inferno * 3, 0.25, 0.35, 0.25, 0.02);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.8f, 0.8f);
            player.sendActionBar(color("&6✦ INFERNO &f+" + String.format(java.util.Locale.US, "%.1f", bonus) + " damage"));
            return;
        }
        cursor += voidChance;
        if (voidStrike > 0 && roll < cursor) {
            double bonus = 1.5 * voidStrike;
            event.setDamage(event.getDamage() + bonus);
            target.getWorld().spawnParticle(Particle.REVERSE_PORTAL, target.getLocation().add(0, 1, 0), 32 + voidStrike * 10, 0.35, 0.55, 0.35, 0.12);
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 20 + voidStrike * 6, 0.3, 0.45, 0.3, 0.25);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.7f);
            player.sendActionBar(color("&5✦ VOID STRIKE &f+" + String.format(java.util.Locale.US, "%.1f", bonus) + " damage"));
            return;
        }
        cursor += frostChance;
        if (frost > 0 && roll < cursor) {
            double bonus = 0.6 * frost;
            event.setDamage(event.getDamage() + bonus);
            target.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS, 30 + frost * 15, Math.min(1, frost - 1), true, true, true));
            target.getWorld().spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 1, 0), 24 + frost * 7, 0.35, 0.5, 0.35, 0.03);
            target.getWorld().spawnParticle(Particle.CLOUD, target.getLocation().add(0, 1, 0), 14 + frost * 4, 0.25, 0.35, 0.25, 0.02);
            target.getWorld().playSound(target.getLocation(), Sound.BLOCK_GLASS_BREAK, 0.65f, 1.5f);
            player.sendActionBar(color("&b✦ FROSTBITE &f+" + String.format(java.util.Locale.US, "%.1f", bonus) + " damage"));
            return;
        }
        cursor += echoChance;
        if (echo > 0 && echoReady && roll < cursor) {
            double bonus = 2.0 * echo;
            echoCooldown.put(player.getUniqueId(), now + 8000L);
            event.setDamage(event.getDamage() + bonus);
            target.getWorld().spawnParticle(Particle.SONIC_BOOM, target.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
            target.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, target.getLocation().add(0, 1, 0), 22, 0.4, 0.55, 0.4, 0.06);
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 26, 0.35, 0.45, 0.35, 0.2);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.5f, 1.35f);
            player.sendActionBar(color("&d✦ ECHO BURST &f+" + String.format(java.util.Locale.US, "%.1f", bonus) + " damage"));
        }
    }

    private void fillFrame(Inventory inv) {
        ItemStack pane = item(Material.BLUE_STAINED_GLASS_PANE, " ");
        for (int slot = 0; slot < inv.getSize(); slot++) {
            if (slot < 9 || slot >= inv.getSize() - 9 || slot % 9 == 0 || slot % 9 == 8) inv.setItem(slot, pane);
        }
    }

    private String categoryTitle(String category) {
        return switch (category) {
            case "food" -> "&6Food Shop";
            case "misc" -> "&5Miscellaneous";
            case "mace" -> "&bMace Shop";
            case "blocks" -> "&6Blocks Shop";
            case "combat" -> "&cCombat Shop";
            case "tools" -> "&aTools Shop";
            default -> "&bMarketplace";
        };
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(color(name));
        meta.setLore(java.util.Arrays.stream(lore).map(this::color).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private String color(String text) { return ChatColor.translateAlternateColorCodes('&', text); }
    private record ShopEntry(Material material, int price, int amount, String name, String description) { }
    private static final class MainShopHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
    private record CategoryHolder(String category, int page) implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
    private static final class EnchantShopHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}
