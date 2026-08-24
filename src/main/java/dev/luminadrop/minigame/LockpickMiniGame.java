package dev.luminadrop.minigame;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.drop.ActiveDrop;
import dev.luminadrop.scheduler.UniversalScheduler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * High-octane Lockpicking QTE Mini-Game for cracking Airdrop containers.
 */
public class LockpickMiniGame {

    private final LuminaDrop plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, GameSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<UUID, Long> playerCooldowns = new ConcurrentHashMap<>();

    public LockpickMiniGame(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    public void startLockpicking(Player player, ActiveDrop drop) {
        UUID playerId = player.getUniqueId();

        // Check fail cooldown
        if (playerCooldowns.containsKey(playerId)) {
            long remainingMs = playerCooldowns.get(playerId) - System.currentTimeMillis();
            if (remainingMs > 0) {
                int seconds = (int) Math.ceil(remainingMs / 1000.0);
                player.sendMessage(mm.deserialize(
                        plugin.getMessages().getString("prefix", "") +
                                "<red>Замок заблокирован системой безопасности! Подождите <yellow>" + seconds + "с</yellow>.</red>"
                ));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            } else {
                playerCooldowns.remove(playerId);
            }
        }

        // Cancel previous session if any
        stopSession(playerId);

        // Determine green zone slots (2 slots out of slots 9-17)
        int targetSlot = ThreadLocalRandom.current().nextInt(10, 17); // Random slot in middle row
        GameSession session = new GameSession(player, drop, targetSlot);
        activeSessions.put(playerId, session);
        session.openGui();
        session.startTicker();
    }

    public void handleGuiClick(Player player, int rawSlot) {
        GameSession session = activeSessions.get(player.getUniqueId());
        if (session == null) return;

        session.handleClick(rawSlot);
    }

    public void stopSession(UUID playerId) {
        GameSession session = activeSessions.remove(playerId);
        if (session != null) {
            session.cancel();
        }
    }

    public boolean isInSession(UUID playerId) {
        return activeSessions.containsKey(playerId);
    }

    public class GameSession {
        private final Player player;
        private final ActiveDrop drop;
        private final int targetSlot;
        private final Inventory inv;
        private int currentCursorSlot = 9;
        private boolean movingRight = true;
        private UniversalScheduler.TaskWrapper ticker;
        private boolean completed = false;

        public GameSession(Player player, ActiveDrop drop, int targetSlot) {
            this.player = player;
            this.drop = drop;
            this.targetSlot = targetSlot;
            this.inv = Bukkit.createInventory(null, 27, mm.deserialize("<gradient:#f12711:#f5af19><b>⚡ ВЗЛОМ ЗАМКА АИРДРОПА ⚡</b></gradient>"));
        }

        public void openGui() {
            renderFrame();
            player.openInventory(inv);
            player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1.0f, 1.2f);
        }

        public void startTicker() {
            this.ticker = plugin.getScheduler().runTimerAtLocation(player.getLocation(), () -> {
                if (!player.isOnline() || completed) {
                    cancel();
                    return;
                }

                // Move cursor
                if (movingRight) {
                    currentCursorSlot++;
                    if (currentCursorSlot >= 17) {
                        currentCursorSlot = 17;
                        movingRight = false;
                    }
                } else {
                    currentCursorSlot--;
                    if (currentCursorSlot <= 9) {
                        currentCursorSlot = 9;
                        movingRight = true;
                    }
                }

                renderFrame();
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.4f, 1.8f);
            }, 2L, 2L);
        }

        public void renderFrame() {
            // Fill background
            ItemStack darkGlass = createItem(Material.BLACK_STAINED_GLASS_PANE, " ");
            for (int i = 0; i < 27; i++) {
                if (i < 9 || i >= 18) {
                    inv.setItem(i, darkGlass);
                }
            }

            // Render Track (Slots 9 to 17)
            for (int slot = 9; slot <= 17; slot++) {
                if (slot == currentCursorSlot) {
                    // Moving Lockpick Cursor
                    inv.setItem(slot, createItem(Material.TRIPWIRE_HOOK, "<gradient:#00f2fe:#4facfe><b>▶ ОТМЫЧКА ◀</b></gradient>"));
                } else if (slot == targetSlot || slot == targetSlot + 1) {
                    // Target Sweet Spot
                    inv.setItem(slot, createItem(Material.LIME_STAINED_GLASS_PANE, "<green><b>[ ЗОНА ВЗЛОМА ]</b></green>"));
                } else {
                    inv.setItem(slot, createItem(Material.RED_STAINED_GLASS_PANE, "<dark_gray>Зона сбоя</dark_gray>"));
                }
            }

            // Big Action Button in Center Bottom
            List<Component> actionLore = List.of(
                    mm.deserialize("<gray>Нажмите ЛКМ в момент, когда отмычка</gray>"),
                    mm.deserialize("<gray>находится в <green><b>ЗЕЛЕНОЙ ЗОНЕ</b></green>!</gray>"),
                    Component.empty(),
                    mm.deserialize("<yellow>⚡ Успех: <green>Мгновенный взлом и лут</green></yellow>"),
                    mm.deserialize("<red>☠ Ошибка: <dark_red>Удар током и тревога</dark_red></red>")
            );
            inv.setItem(22, createItem(Material.LEVER, "<gradient:#ffe259:#ffa751><b>[ КЛИКНИ ДЛЯ ВЗЛОМА ]</b></gradient>", actionLore));
        }

        public void handleClick(int rawSlot) {
            if (completed) return;
            completed = true;
            cancel();

            boolean isSuccess = (currentCursorSlot == targetSlot || currentCursorSlot == targetSlot + 1);

            if (isSuccess) {
                onSuccess();
            } else {
                onFail();
            }
        }

        private void onSuccess() {
            player.closeInventory();
            activeSessions.remove(player.getUniqueId());

            // Unlock drop immediately
            drop.unlock();
            drop.claim(player);

            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0f, 1.5f);
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            player.spawnParticle(Particle.FIREWORKS_SPARK, player.getLocation().add(0, 1.5, 0), 40, 0.5, 0.5, 0.5, 0.1);

            player.sendMessage(mm.deserialize(
                    plugin.getMessages().getString("prefix", "") +
                            "<green><b>УСПЕШНЫЙ ВЗЛОМ!</b></green> <gray>Вы мастерски вскрыли замок отмычкой!</gray>"
            ));

            // Open shared loot immediately
            plugin.getScheduler().runAtLocation(player.getLocation(), () -> {
                player.openInventory(drop.getSharedInventory());
            });
        }

        private void onFail() {
            player.closeInventory();
            activeSessions.remove(player.getUniqueId());

            // Put on 8-second security lockout
            playerCooldowns.put(player.getUniqueId(), System.currentTimeMillis() + 8000);

            // Shock effects & Alarm
            player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BREAK, 1.0f, 0.5f);
            player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.2f);
            player.playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 2.0f, 0.6f);

            player.spawnParticle(Particle.EXPLOSION_LARGE, player.getLocation().add(0, 1, 0), 2, 0.2, 0.2, 0.2, 0.0);
            PotionEffectType slowType = PotionEffectType.getByName("SLOWNESS") != null ? PotionEffectType.getByName("SLOWNESS") : PotionEffectType.SLOW;
            if (slowType != null) {
                player.addPotionEffect(new PotionEffect(slowType, 80, 2, false, false));
            }
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50, 1, false, false));
            player.damage(4.0); // 2 hearts shock damage

            player.sendMessage(mm.deserialize(
                    plugin.getMessages().getString("prefix", "") +
                            "<red><b>ОШИБКА ВЗЛОМА!</b></red> <dark_red>Отмычка сломалась, замок ударил вас током и поднял тревогу!</dark_red>"
            ));

            // Siren alert to nearby players
            for (Player nearby : player.getWorld().getPlayers()) {
                if (nearby.getLocation().distanceSquared(player.getLocation()) <= 2500) { // 50 blocks
                    nearby.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 2.0f, 0.5f);
                }
            }
        }

        public void cancel() {
            if (ticker != null) {
                ticker.cancel();
                ticker = null;
            }
        }

        private ItemStack createItem(Material mat, String name) {
            return createItem(mat, name, Collections.emptyList());
        }

        private ItemStack createItem(Material mat, String name, List<Component> lore) {
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(mm.deserialize(name));
                if (!lore.isEmpty()) {
                    meta.lore(lore);
                }
                item.setItemMeta(meta);
            }
            return item;
        }
    }
}
