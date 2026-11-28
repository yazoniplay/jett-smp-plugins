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

    public SoulEnchantManager(JettMacePlugin plugin, MaceManager maces) {
        this.plugin = plugin;
        this.maces = maces;
    }

    public void openShop(Player player) {
        Inventory inv = Bukkit.createInventory(new ShopHolder(), 45, color("&0Soul Mace &8| &dEnchant Shop"));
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
            "&7Earn 3 from each player kill.",
            "&7Purchases persist through restarts."));
        inv.setItem(40, item(Material.ARROW, "&b&lBack", "&7Return to the Soul Mace menu."));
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
    public void onEnchantShopClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ShopHolder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 1.2f);
        String enchant = switch (event.getRawSlot()) {
            case 11 -> "rift_edge";
            case 13 -> "soulfire";
            case 15 -> "echo_burst";
            default -> "";
        };
        if (event.getRawSlot() == 40) {
            player.closeInventory();
            return;
        }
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMaceEnchantHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!maces.isPlayersMaceItem(hand, player.getUniqueId())) {
            hand = player.getInventory().getItemInOffHand();
        }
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
            target.getWorld().spawnParticle(Particle.SONIC_BOOM, target.getLocation().add(0, 1, 0),
                1, 0, 0, 0, 0);
            target.getWorld().playSound(target.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.45f, 1.5f);
            player.sendActionBar(color("&d✦ ECHO BURST"));
        }
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(color(name));
        meta.setLore(java.util.Arrays.stream(lore).map(this::color).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private static final class ShopHolder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }
}
