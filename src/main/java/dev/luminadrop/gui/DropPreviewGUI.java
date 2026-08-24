package dev.luminadrop.gui;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.guardian.GuardianMob;
import dev.luminadrop.loot.LootItem;
import dev.luminadrop.loot.LootTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Premium Interactive GUI Menu for LuminaDrop with modern Glassmorphism,
 * dynamic gradient headers, Guardian Mob previews, and quick admin controls.
 */
public class DropPreviewGUI {

    private final LuminaDrop plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public DropPreviewGUI(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    /**
     * Opens the Main Hub Menu (54 slots) with animated borders and event stats.
     */
    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, mm.deserialize("<gradient:#ff6a00:#ee0979><b>☄ LuminaDrop • Центр Событий</b></gradient>"));

        // Play open sound
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 1.0f, 1.2f);

        // Fill background borders with luxury stained glass panes
        Material[] borderPillars = {
                Material.BLACK_STAINED_GLASS_PANE,
                Material.PURPLE_STAINED_GLASS_PANE,
                Material.MAGENTA_STAINED_GLASS_PANE,
                Material.CYAN_STAINED_GLASS_PANE
        };

        for (int i = 0; i < 54; i++) {
            boolean isBorder = (i < 9) || (i >= 45) || (i % 9 == 0) || (i % 9 == 8);
            if (isBorder) {
                Material glassMat = borderPillars[(i + (i / 9)) % borderPillars.length];
                inv.setItem(i, createGuiItem(glassMat, " ", null));
            } else {
                inv.setItem(i, createGuiItem(Material.GRAY_STAINED_GLASS_PANE, " ", null));
            }
        }

        // Header: Server Event Statistics
        int activeCount = plugin.getDropManager().getActiveDrops().size();
        int timeUntil = plugin.getDropManager().getTimeUntilNextEvent();
        int minutes = timeUntil / 60;
        int seconds = timeUntil % 60;

        List<String> statsLore = List.of(
                "<dark_gray>─────────────────────────────</dark_gray>",
                "<gray>• Активных аирдропов:</gray> <gold><b>" + activeCount + " шт.</b></gold>",
                "<gray>• До следующего ивента:</gray> <yellow><b>" + minutes + "м " + seconds + "с</b></yellow>",
                "<gray>• Версия ядра сервера:</gray> <aqua>Purpur 1.21.4</aqua>",
                "<dark_gray>─────────────────────────────</dark_gray>",
                "<yellow>▶ Нажмите, чтобы обновить статистику</yellow>"
        );
        inv.setItem(4, createGuiItem(Material.NETHER_STAR, "<gradient:#ffe259:#ffa751><b>⚡ СТАТУС СОБЫТИЙ СЕРВЕРА</b></gradient>", statsLore, true));

        // Quick Compass Navigator Button
        List<String> compassLore = List.of(
                "<dark_gray>─────────────────────────────</dark_gray>",
                "<gray>Нажмите, чтобы навести компас</gray>",
                "<gray>на ближайший упавший аирдроп.</gray>",
                "<dark_gray>─────────────────────────────</dark_gray>",
                "<green>▶ Нажмите для навигации</green>"
        );
        inv.setItem(2, createGuiItem(Material.COMPASS, "<gradient:#00c6ff:#0072ff><b>🧭 Компас-Навигатор</b></gradient>", compassLore));

        // Event Timer Info Button
        List<String> clockLore = List.of(
                "<dark_gray>─────────────────────────────</dark_gray>",
                "<gray>Автоматические аирдропы падают</gray>",
                "<gray>каждые <yellow>" + (plugin.getConfig().getInt("auto-event.interval", 1800) / 60) + " минут</yellow>.</gray>",
                "<dark_gray>─────────────────────────────</dark_gray>"
        );
        inv.setItem(6, createGuiItem(Material.CLOCK, "<gradient:#f857a6:#ff5858><b>⏱️ Расписание Ивентов</b></gradient>", clockLore));

        // Center: 4 Tiers Display
        int[] tierSlots = {20, 22, 24, 26};
        int index = 0;

        for (LootTier tier : plugin.getDropManager().getTiers().values()) {
            if (index >= tierSlots.length) break;

            List<String> tierLore = new ArrayList<>();
            tierLore.add("<dark_gray>─────────────────────────────</dark_gray>");
            tierLore.add("<gray>• Время разблокировки:</gray> <yellow><b>" + tier.getUnlockTime() + " сек.</b></yellow>");
            tierLore.add("<gray>• Количество наград:</gray> <aqua><b>" + tier.getMinItems() + " - " + tier.getMaxItems() + " шт.</b></aqua>");

            if (!tier.getGuardians().isEmpty()) {
                tierLore.add("<gray>• Охрана:</gray> <red><b>" + tier.getGuardians().size() + "x Стражей-Боссов</b></red>");
            } else {
                tierLore.add("<gray>• Охрана:</gray> <green>Безопасная зона</green>");
            }

            tierLore.add("<dark_gray>─────────────────────────────</dark_gray>");
            tierLore.add("<yellow>▶ ЛКМ:</yellow> <gray>Посмотреть весь лут и шансы</gray>");
            if (player.hasPermission("luminadrop.admin")) {
                tierLore.add("<gold>▶ ПКМ:</gold> <green>Заспавнить аирдроп у себя</green>");
            }

            Material iconMat = switch (tier.getId().toLowerCase()) {
                case "common" -> Material.CHEST;
                case "rare" -> Material.BARREL;
                case "mythic" -> Material.ENDER_CHEST;
                case "celestial" -> Material.BEACON;
                default -> tier.getChestType();
            };

            inv.setItem(tierSlots[index++], createGuiItem(iconMat, tier.getDisplayName(), tierLore, true));
        }

        // Bottom Bar Admin & Close Actions
        if (player.hasPermission("luminadrop.admin")) {
            List<String> spawnRandomLore = List.of(
                    "<dark_gray>─────────────────────────────</dark_gray>",
                    "<gray>Выбирает случайную безопасную точку</gray>",
                    "<gray>на карте и сбрасывает аирдроп.</gray>",
                    "<dark_gray>─────────────────────────────</dark_gray>",
                    "<green>▶ Нажмите для запуска события</green>"
            );
            inv.setItem(47, createGuiItem(Material.EMERALD_BLOCK, "<gradient:#11998e:#38ef7d><b>➕ Запустить Случайный Аирдроп</b></gradient>", spawnRandomLore));

            List<String> stopLore = List.of(
                    "<dark_gray>─────────────────────────────</dark_gray>",
                    "<gray>Принудительно удаляет все активные</gray>",
                    "<gray>контейнеры, голограммы и стражей.</gray>",
                    "<dark_gray>─────────────────────────────</dark_gray>",
                    "<red>▶ Нажмите для остановки всех событий</red>"
            );
            inv.setItem(51, createGuiItem(Material.TNT, "<gradient:#ff416c:#ff4b2b><b>🛑 Остановить Все Аирдропы</b></gradient>", stopLore));
        }

        // Close button in center bottom
        inv.setItem(49, createGuiItem(Material.BARRIER, "<red><b>✖ Закрыть меню</b></red>", List.of("<gray>Нажмите, чтобы выйти из меню</gray>")));

        player.openInventory(inv);
    }

    /**
     * Opens the Detailed Tier Loot Preview (54 slots) showcasing items, chances, and guardian mobs.
     */
    public void openTierPreview(Player player, LootTier tier) {
        Inventory inv = Bukkit.createInventory(null, 54, mm.deserialize("<gray>Награды: </gray>" + tier.getDisplayName()));

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.4f);

        // Fill background borders
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, createGuiItem(Material.BLACK_STAINED_GLASS_PANE, " ", null));
        }

        // Display loot items in grid (slots 0 to 44)
        List<ItemStack> previewItems = tier.generateLoot();
        for (int i = 0; i < Math.min(45, previewItems.size()); i++) {
            ItemStack item = previewItems.get(i);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<Component> currentLore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                currentLore.add(Component.empty());
                currentLore.add(mm.deserialize("<gold>★ Возможная награда за захват</gold>"));
                meta.lore(currentLore);
                item.setItemMeta(meta);
            }
            inv.setItem(i, item);
        }

        // Bottom Navigation
        inv.setItem(45, createGuiItem(Material.ARROW, "<yellow><b>← Назад в меню тиров</b></yellow>", List.of("<gray>Вернуться к выбору событий</gray>")));

        if (player.hasPermission("luminadrop.admin")) {
            inv.setItem(49, createGuiItem(Material.FIREWORK_ROCKET, "<gradient:#ffe259:#ffa751><b>⚡ Заспавнить этот тир</b></gradient>",
                    List.of("<gray>Нажмите, чтобы сбросить </gray>" + tier.getDisplayName() + "<gray> на вашу позицию.</gray>")));
        }

        inv.setItem(53, createGuiItem(Material.COMPASS, "<gradient:#00c6ff:#0072ff><b>🧭 Навести Компас</b></gradient>",
                List.of("<gray>Навести компас на ближайший аирдроп</gray>")));

        player.openInventory(inv);
    }

    private ItemStack createGuiItem(Material material, String name, List<String> lore) {
        return createGuiItem(material, name, lore, false);
    }

    private ItemStack createGuiItem(Material material, String name, List<String> lore, boolean glow) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null && !name.isEmpty()) {
                meta.displayName(mm.deserialize(name));
            }
            if (lore != null && !lore.isEmpty()) {
                List<Component> compLore = new ArrayList<>();
                for (String line : lore) {
                    compLore.add(mm.deserialize(line));
                }
                meta.lore(compLore);
            }
            if (glow) {
                meta.addEnchant(Enchantment.LUCK, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }
}
