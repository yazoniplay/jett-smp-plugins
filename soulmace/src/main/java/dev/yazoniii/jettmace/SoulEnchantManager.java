package dev.yazoniii.jettmace;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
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

    private static final Map<String, List<ShopEntry>> CATEGORIES = Map.of(
        "food", List.of(
            new ShopEntry(Material.COOKED_BEEF, 8, 8, "&6Steak", "&7A reliable food supply."),
            new ShopEntry(Material.GOLDEN_CARROT, 12, 8, "&eGolden Carrots", "&7Premium food with strong saturation."),
            new ShopEntry(Material.GOLDEN_APPLE, 28, 2, "&6Golden Apple", "&7A clutch survival snack."),
            new ShopEntry(Material.BAKED_POTATO, 5, 16, "&6Baked Potatoes", "&7Simple food for long sessions."),
            new ShopEntry(Material.COOKED_CHICKEN, 7, 8, "&fCooked Chicken", "&7A quick food refill.")
        ),
        "misc", List.of(
            new ShopEntry(Material.ENDER_PEARL, 14, 4, "&5Ender Pearls", "&7Quick repositioning."),
            new ShopEntry(Material.EXPERIENCE_BOTTLE, 10, 8, "&bBottle o' Enchanting", "&7A little extra experience."),
            new ShopEntry(Material.FIREWORK_ROCKET, 9, 8, "&cFirework Rockets", "&7Useful for elytra travel."),
            new ShopEntry(Material.NAME_TAG, 18, 1, "&eName Tag", "&7Give a mob a name."),
            new ShopEntry(Material.LEAD, 8, 2, "&fLead", "&7Move passive mobs around.")
        ),
        "mace", List.of(
            new ShopEntry(Material.WIND_CHARGE, 12, 8, "&bWind Charges", "&7Movement and mace-tech utility."),
            new ShopEntry(Material.BREEZE_ROD, 24, 2, "&3Breeze Rods", "&7A key mace-crafting ingredient."),
            new ShopEntry(Material.HEAVY_CORE, 180, 1, "&8Heavy Core", "&7A rare mace component.")
        ),
        "blocks", List.of(
            new ShopEntry(Material.COBBLESTONE, 2, 32, "&7Cobblestone", "&7A basic building block."),
            new ShopEntry(Material.OAK_PLANKS, 3, 32, "&6Oak Planks", "&7Warm building material."),
            new ShopEntry(Material.GLASS, 5, 16, "&fGlass", "&7Clean windows and details."),
            new ShopEntry(Material.OBSIDIAN, 16, 8, "&5Obsidian", "&7Strong and blast resistant."),
            new ShopEntry(Material.GLOWSTONE, 10, 8, "&eGlowstone", "&7Bright decorative lighting."),
            new ShopEntry(Material.END_STONE, 8, 16, "&dEnd Stone", "&7A distinct pale building block.")
        ),
        "combat", List.of(
            new ShopEntry(Material.SHIELD, 22, 1, "&fShield", "&7A defensive off-hand option."),
            new ShopEntry(Material.ARROW, 5, 16, "&7Arrows", "&7Ammunition for ranged weapons."),
            new ShopEntry(Material.CROSSBOW, 35, 1, "&6Crossbow", "&7A ranged combat tool."),
            new ShopEntry(Material.TRIDENT, 95, 1, "&bTrident", "&7A rare multi-purpose weapon.")
        ),
        "tools", List.of(
            new ShopEntry(Material.IRON_PICKAXE, 24, 1, "&fIron Pickaxe", "&7Reliable mining tool."),
            new ShopEntry(Material.IRON_AXE, 22, 1, "&fIron Axe", "&7A sturdy utility tool."),
            new ShopEntry(Material.IRON_SHOVEL, 14, 1, "&fIron Shovel", "&7For clearing terrain."),
            new ShopEntry(Material.SHEARS, 12, 1, "&fShears", "&7Useful for leaves and wool.")
        )
    );

    public SoulEnchantManager(JettMacePlugin plugin, MaceManager maces) {
        this.plugin = plugin;
        this.maces = maces;
    }

    public void openMainShop(Player player) {
        Inventory inv = Bukkit.createInventory(new MainShopHolder(), 54, color("&0✦ JETT SMP &8| &bMarketplace"));
        fillFrame(inv);
        inv.setItem(4, item(Material.NETHER_STAR, "&b&lJETT MARKETPLACE",
            "&7Browse the server's shops and supplies.",
            "&7Your balance: &d" + maces.getEssence(player.getUniqueId()) + " Soul Essence",
            "&8Earn Essence through player kills."));
        inv.setItem(19, categoryItem(Material.COOKED_BEEF, "&6&lFood Shop", "food", "&7Food, golden carrots and survival supplies."));
        inv.setItem(21, categoryItem(Material.ENDER_PEARL, "&5&lMiscellaneous", "misc", "&7Utility items and useful consumables."));
        inv.setItem(23, categoryItem(Material.HEAVY_CORE, "&b&lMace Shop", "mace", "&7Wind charges, breeze rods and mace materials."));
        inv.setItem(25, categoryItem(Material.BRICKS, "&6&lBlocks Shop", "blocks", "&7Building blocks and decorative materials."));
        inv.setItem(28, categoryItem(Material.SHIELD, "&c&lCombat Shop", "combat", "&7Weapons and combat supplies."));
        inv.setItem(30, categoryItem(Material.DIAMOND_PICKAXE, "&a&lTools Shop", "tools", "&7Mining and utility equipment."));
        inv.setItem(32, item(Material.ENCHANTED_BOOK, "&d&lSoul Enchant Shop",
            "&7Permanent custom Soul Mace enchantments.",
            "&7Current Essence: &d" + maces.getEssence(player.getUniqueId()),
            "&eClick to open the enchant forge."));
        inv.setItem(49, item(Material.AMETHYST_SHARD, "&d&lSOUL ESSENCE",
            "&f" + maces.getEssence(player.getUniqueId()) + " available",
            "&7The marketplace currency.", "&8Earn 3 Essence per player kill."));
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.75f, 1.25f);
    }

    private ItemStack categoryItem(Material material, String name, String category, String description) {
        return item(material, name, description, "&8Category: &b" + category.toUpperCase(), "&eClick to browse");
    }

    private void openCategory(Player player, String category) {
        List<ShopEntry> entries = CATEGORIES.get(category);
        if (entries == null) return;
        Inventory inv = Bukkit.createInventory(new CategoryHolder(category), 54,
            color("&0Marketplace &8| " + categoryTitle(category)));
        fillFrame(inv);
        inv.setItem(4, item(Material.NETHER_STAR, "&b&l" + categoryTitle(category).toUpperCase(),
            "&7Spend Soul Essence on server supplies.",
            "&7Balance: &d" + maces.getEssence(player.getUniqueId()),
            "&8Click an item to purchase it."));
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        for (int i = 0; i < entries.size(); i++) {
            ShopEntry entry = entries.get(i);
            inv.setItem(slots[i], item(entry.material(), entry.name(), entry.description(),
                "&7Quantity: &f" + entry.amount(), "&7Price: &d" + entry.price() + " Soul Essence",
                maces.getEssence(player.getUniqueId()) >= entry.price() ? "&aClick to purchase" : "&cNot enough Essence"));
        }
        inv.setItem(49, item(Material.AMETHYST_SHARD, "&dBalance: &f" + maces.getEssence(player.getUniqueId()),
            "&7Soul Essence available."));
        inv.setItem(45, item(Material.ARROW, "&b&lBack to Marketplace", "&7Return to all categories."));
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
            "&7Permanent custom enchantments for your mace.",
            "&7Your balance: &d" + maces.getEssence(id) + " Soul Essence",
            "&8Earn 3 Essence per player kill."));
        addEnchant(inv, id, 11, "rift_edge", Material.DIAMOND_SWORD, "&b&lRift Edge",
            "&7+2.5% mace damage per rank.", "A clean damage increase.");
        addEnchant(inv, id, 13, "soulfire", Material.BLAZE_POWDER, "&c&lSoulfire",
            "&7Chance to ignite targets on hit.", "12% chance per rank.");
        addEnchant(inv, id, 15, "echo_burst", Material.ECHO_SHARD, "&d&lEcho Burst",
            "&7Chance for a sonic burst and bonus damage.", "Short internal cooldown.");
        inv.setItem(31, item(Material.AMETHYST_SHARD, "&dSoul Essence",
            "&f" + maces.getEssence(id) + " available",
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
        boolean canBuy = !maxed && maces.getEssence(id) >= cost;
        inv.setItem(slot, item(maxed ? Material.NETHER_STAR : canBuy ? icon : Material.GRAY_DYE,
            name, "&7Current rank: &d" + level + "&8/&d3", effect, "&8" + flavour,
            maxed ? "&aMAX RANK" : "&7Next rank: &d" + cost + " Essence",
            canBuy ? "&eClick to purchase" : maxed ? "&aFully unlocked" : "&cNot enough Essence"));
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
            List<ShopEntry> entries = CATEGORIES.get(holder.category());
            if (entries == null) return;
            int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
            for (int i = 0; i < entries.size(); i++) {
                if (slots[i] != event.getRawSlot()) continue;
                purchaseEntry(player, entries.get(i));
                openCategory(player, holder.category());
                return;
            }
            return;
        }
        if (top.getHolder() instanceof EnchantShopHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) return;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.2f);
            String enchant = switch (event.getRawSlot()) {
                case 11 -> "rift_edge";
                case 13 -> "soulfire";
                case 15 -> "echo_burst";
                default -> "";
            };
            if (event.getRawSlot() == 40) { openMainShop(player); return; }
            if (enchant.isEmpty()) return;
            if (maces.purchaseEnchant(player.getUniqueId(), enchant)) {
                maces.refreshMace(player);
                player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.9f, 1.25f);
                player.sendMessage(color("&8[&dSOUL FORGE&8] &aEnchantment upgraded!"));
                player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1, 0),
                    35, 0.5, 0.7, 0.5, 0.6);
            } else {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
                player.sendMessage(color("&8[&dSOUL FORGE&8] &cNot enough Essence or this enchant is maxed."));
            }
            openShop(player);
        }
    }

    private void purchaseEntry(Player player, ShopEntry entry) {
        UUID id = player.getUniqueId();
        ItemStack reward = new ItemStack(entry.material(), entry.amount());
        Inventory preview = Bukkit.createInventory(null, 36);
        preview.setContents(player.getInventory().getStorageContents());
        if (!preview.addItem(reward.clone()).isEmpty()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
            player.sendMessage(color("&cYour inventory does not have enough room."));
            return;
        }
        if (!maces.spendEssence(id, entry.price())) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.8f);
            player.sendMessage(color("&cNot enough Soul Essence."));
            return;
        }
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(reward);
        if (!overflow.isEmpty()) {
            maces.addEssence(id, entry.price());
            player.sendMessage(color("&cPurchase cancelled because your inventory became full."));
            return;
        }
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.35f);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0),
            12, 0.35, 0.5, 0.35, 0.02);
        player.sendMessage(color("&8[&bJETT MARKET&8] &aPurchased &f" + entry.amount() + "x "
            + entry.material().name().toLowerCase().replace('_', ' ') + " &afor &d" + entry.price() + " Soul Essence&a."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMaceEnchantHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!maces.isPlayersMaceItem(hand, player.getUniqueId())) hand = player.getInventory().getItemInOffHand();
        if (!maces.isPlayersMaceItem(hand, player.getUniqueId())) return;
        int fire = maces.getEnchantLevel(player.getUniqueId(), "soulfire");
        if (fire > 0 && Math.random() < 0.12 * fire) {
            target.setFireTicks(Math.max(target.getFireTicks(), 30 * fire));
            target.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, target.getLocation().add(0, 1, 0),
                10 + fire * 4, 0.25, 0.35, 0.25, 0.01);
            player.playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.45f, 1.5f);
        }
        int echo = maces.getEnchantLevel(player.getUniqueId(), "echo_burst");
        long now = System.currentTimeMillis();
        long readyAt = echoCooldown.getOrDefault(player.getUniqueId(), 0L);
        if (echo > 0 && now >= readyAt && Math.random() < 0.08 * echo) {
            echoCooldown.put(player.getUniqueId(), now + 8000L);
            event.setDamage(event.getDamage() + (1.5 * echo));
            target.getWorld().spawnParticle(Particle.SONIC_BOOM, target.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.45f, 1.5f);
            player.sendActionBar(color("&d✦ ECHO BURST"));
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
    private record CategoryHolder(String category) implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
    private static final class EnchantShopHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}
