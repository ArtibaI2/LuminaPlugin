package dev.luminadrop.guardian;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class GuardianMob {

    private final EntityType type;
    private final String customName;
    private final double maxHealth;
    private final Material helmet;
    private final Material chestplate;
    private final Material leggings;
    private final Material boots;
    private final Material mainHand;

    public GuardianMob(EntityType type, String customName, double maxHealth,
                       Material helmet, Material chestplate, Material leggings, Material boots, Material mainHand) {
        this.type = type != null ? type : EntityType.WITHER_SKELETON;
        this.customName = customName;
        this.maxHealth = maxHealth;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.mainHand = mainHand;
    }

    public LivingEntity spawn(Location location) {
        if (location.getWorld() == null) return null;

        var entity = location.getWorld().spawnEntity(location, type);
        if (entity instanceof LivingEntity living) {
            living.setCustomNameVisible(true);
            if (customName != null && !customName.isEmpty()) {
                living.customName(MiniMessage.miniMessage().deserialize(customName));
            }

            var attr = living.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(maxHealth);
                living.setHealth(maxHealth);
            }

            EntityEquipment eq = living.getEquipment();
            if (eq != null) {
                if (helmet != null) eq.setHelmet(new ItemStack(helmet));
                if (chestplate != null) eq.setChestplate(new ItemStack(chestplate));
                if (leggings != null) eq.setLeggings(new ItemStack(leggings));
                if (boots != null) eq.setBoots(new ItemStack(boots));
                if (mainHand != null) eq.setItemInMainHand(new ItemStack(mainHand));

                eq.setHelmetDropChance(0.0f);
                eq.setChestplateDropChance(0.0f);
                eq.setLeggingsDropChance(0.0f);
                eq.setBootsDropChance(0.0f);
                eq.setItemInMainHandDropChance(0.0f);
            }

            living.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 1, false, false));
            living.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false));

            return living;
        }

        return null;
    }
}
