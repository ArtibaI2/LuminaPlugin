package dev.luminadrop.loot;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class LootItem {

    private final Material material;
    private final int minAmount;
    private final int maxAmount;
    private final double chance;
    private final String customName;
    private final List<String> lore;
    private final Map<Enchantment, Integer> enchantments;

    public LootItem(Material material, int minAmount, int maxAmount, double chance,
                    String customName, List<String> lore, Map<String, Integer> rawEnchants) {
        this.material = material;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.chance = chance;
        this.customName = customName;
        this.lore = lore != null ? lore : new ArrayList<>();
        this.enchantments = new HashMap<>();

        if (rawEnchants != null) {
            for (Map.Entry<String, Integer> entry : rawEnchants.entrySet()) {
                Enchantment enchant = Enchantment.getByKey(NamespacedKey.minecraft(entry.getKey().toLowerCase()));
                if (enchant != null) {
                    this.enchantments.put(enchant, entry.getValue());
                }
            }
        }
    }

    public boolean shouldDrop() {
        return ThreadLocalRandom.current().nextDouble(100.0) <= chance;
    }

    public ItemStack buildItemStack() {
        int amount = minAmount >= maxAmount ? minAmount : ThreadLocalRandom.current().nextInt(minAmount, maxAmount + 1);
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            MiniMessage mm = MiniMessage.miniMessage();

            if (customName != null && !customName.isEmpty()) {
                meta.displayName(mm.deserialize(customName));
            }

            if (!lore.isEmpty()) {
                List<Component> componentLore = new ArrayList<>();
                for (String line : lore) {
                    componentLore.add(mm.deserialize(line));
                }
                meta.lore(componentLore);
            }

            for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }

            item.setItemMeta(meta);
        }

        return item;
    }

    public Material getMaterial() {
        return material;
    }

    public double getChance() {
        return chance;
    }
}
