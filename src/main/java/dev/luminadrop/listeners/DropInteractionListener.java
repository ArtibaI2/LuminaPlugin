package dev.luminadrop.listeners;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.drop.ActiveDrop;
import dev.luminadrop.loot.LootTier;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class DropInteractionListener implements Listener {

    private final LuminaDrop plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public DropInteractionListener(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        // Check if player holds Tracker Compass
        if (event.getItem() != null && event.getItem().getType() == Material.COMPASS) {
            var meta = event.getItem().getItemMeta();
            if (meta != null && meta.displayName() != null) {
                plugin.getCompassTracker().trackNearestDrop(player);
                return;
            }
        }

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        ActiveDrop drop = plugin.getDropManager().getDropAtLocation(block.getLocation());
        if (drop == null) return;

        // Cancel vanilla chest & enderchest opening behavior
        event.setCancelled(true);

        if (!drop.isUnlocked()) {
            // Trigger Lockpick Mini-Game!
            plugin.getLockpickMiniGame().startLockpicking(player, drop);
            return;
        }

        // Trigger claim on first successful open
        if (!drop.isClaimed()) {
            drop.claim(player);
        }

        // Open the shared airdrop container!
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 1.0f, 1.0f);
        player.openInventory(drop.getSharedInventory());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            plugin.getLockpickMiniGame().stopSession(player.getUniqueId());
        }

        for (ActiveDrop drop : plugin.getDropManager().getActiveDrops()) {
            if (event.getInventory().equals(drop.getSharedInventory())) {
                drop.checkAutoRemove();
                break;
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getLockpickMiniGame().stopSession(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || event.getCurrentItem() == null) return;

        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());

        // Handle Lockpick QTE Mini-game click
        if (title.contains("ВЗЛОМ ЗАМКА АИРДРОПА")) {
            event.setCancelled(true);
            plugin.getLockpickMiniGame().handleGuiClick(player, event.getRawSlot());
            return;
        }

        // Handling Main Hub Menu
        if (title.contains("LuminaDrop • Центр Событий")) {
            event.setCancelled(true);
            Material itemMat = event.getCurrentItem().getType();
            int slot = event.getRawSlot();

            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);

            // Close button
            if (itemMat == Material.BARRIER) {
                player.closeInventory();
                return;
            }

            // Compass button
            if (itemMat == Material.COMPASS) {
                player.closeInventory();
                plugin.getCompassTracker().trackNearestDrop(player);
                return;
            }

            // Stats button refresh
            if (itemMat == Material.NETHER_STAR) {
                plugin.getDropPreviewGUI().openMainMenu(player);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);
                return;
            }

            // Admin: Spawn random drop
            if (itemMat == Material.EMERALD_BLOCK && player.hasPermission("luminadrop.admin")) {
                player.closeInventory();
                plugin.getDropManager().spawnRandomAutoDrop();
                player.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<green>Случайный аирдроп запущен!</green>"));
                return;
            }

            // Admin: Stop all drops
            if (itemMat == Material.TNT && player.hasPermission("luminadrop.admin")) {
                player.closeInventory();
                int count = plugin.getDropManager().getActiveDrops().size();
                plugin.getDropManager().stopAllDrops();
                player.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<red>Все активные аирдропы (" + count + " шт.) остановлены.</red>"));
                return;
            }

            // Tier Selection slots: 20, 22, 24, 26
            int[] tierSlots = {20, 22, 24, 26};
            int index = 0;
            for (LootTier tier : plugin.getDropManager().getTiers().values()) {
                if (index < tierSlots.length && slot == tierSlots[index]) {
                    if (event.isRightClick() && player.hasPermission("luminadrop.admin")) {
                        // Admin quick spawn
                        player.closeInventory();
                        plugin.getDropManager().spawnDrop(player.getLocation().getBlock().getLocation(), tier);
                        player.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<green>Аирдроп " + tier.getDisplayName() + "<green> заспавнен у вас!</green>"));
                    } else {
                        // Open Loot Preview
                        plugin.getDropPreviewGUI().openTierPreview(player, tier);
                    }
                    return;
                }
                index++;
            }
        }

        // Handling Tier Preview Menu
        if (title.contains("Награды: ")) {
            event.setCancelled(true);
            Material itemMat = event.getCurrentItem().getType();

            // Back button
            if (itemMat == Material.ARROW) {
                plugin.getDropPreviewGUI().openMainMenu(player);
                return;
            }

            // Compass button
            if (itemMat == Material.COMPASS) {
                player.closeInventory();
                plugin.getCompassTracker().trackNearestDrop(player);
                return;
            }

            // Admin: Spawn this tier
            if (itemMat == Material.FIREWORK_ROCKET && player.hasPermission("luminadrop.admin")) {
                for (LootTier tier : plugin.getDropManager().getTiers().values()) {
                    String plainTierName = PlainTextComponentSerializer.plainText().serialize(mm.deserialize(tier.getDisplayName()));
                    if (title.contains(plainTierName)) {
                        player.closeInventory();
                        plugin.getDropManager().spawnDrop(player.getLocation().getBlock().getLocation(), tier);
                        player.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<green>Аирдроп " + tier.getDisplayName() + "<green> успешно заспавнен!</green>"));
                        return;
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        ActiveDrop drop = plugin.getDropManager().getDropAtLocation(block.getLocation());
        if (drop != null) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(mm.deserialize(
                    plugin.getMessages().getString("prefix", "") + "<red>Вы не можете сломать сундук события!</red>"
            ));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (!plugin.getConfig().getBoolean("mechanics.prevent-explosions", true)) return;
        event.blockList().removeIf(block -> plugin.getDropManager().getDropAtLocation(block.getLocation()) != null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (!plugin.getConfig().getBoolean("mechanics.prevent-explosions", true)) return;
        event.blockList().removeIf(block -> plugin.getDropManager().getDropAtLocation(block.getLocation()) != null);
    }
}
