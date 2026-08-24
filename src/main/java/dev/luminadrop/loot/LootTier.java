package dev.luminadrop.loot;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class LootTier {

    private final String id;
    private final String displayName;
    private final Material chestType;
    private final Particle particle;
    private final Sound soundSpawn;
    private final Sound soundUnlock;
    private final int unlockTime;
    private final List<String> hologramLines;
    private final int minItems;
    private final int maxItems;
    private final List<LootItem> lootPool;
    private final List<dev.luminadrop.guardian.GuardianMob> guardians;
    private final int discordColor;

    public LootTier(String id, String displayName, Material chestType, Particle particle,
                    Sound soundSpawn, Sound soundUnlock, int unlockTime,
                    List<String> hologramLines, int minItems, int maxItems, List<LootItem> lootPool,
                    List<dev.luminadrop.guardian.GuardianMob> guardians, int discordColor) {
        this.id = id;
        this.displayName = displayName;
        this.chestType = chestType != null ? chestType : Material.CHEST;
        this.particle = particle != null ? particle : Particle.VILLAGER_HAPPY;
        this.soundSpawn = soundSpawn != null ? soundSpawn : Sound.ENTITY_PLAYER_LEVELUP;
        this.soundUnlock = soundUnlock != null ? soundUnlock : Sound.BLOCK_CHEST_OPEN;
        this.unlockTime = unlockTime;
        this.hologramLines = hologramLines != null ? hologramLines : new ArrayList<>();
        this.minItems = minItems;
        this.maxItems = maxItems;
        this.lootPool = lootPool != null ? lootPool : new ArrayList<>();
        this.guardians = guardians != null ? guardians : new ArrayList<>();
        this.discordColor = discordColor;
    }

    public List<ItemStack> generateLoot() {
        List<ItemStack> result = new ArrayList<>();
        List<LootItem> poolCopy = new ArrayList<>(lootPool);
        Collections.shuffle(poolCopy);

        int targetCount = minItems >= maxItems ? minItems : ThreadLocalRandom.current().nextInt(minItems, maxItems + 1);

        for (LootItem item : poolCopy) {
            if (result.size() >= targetCount) {
                break;
            }
            if (item.shouldDrop()) {
                result.add(item.buildItemStack());
            }
        }

        if (result.isEmpty() && !poolCopy.isEmpty()) {
            result.add(poolCopy.get(0).buildItemStack());
        }

        return result;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getChestType() {
        return chestType;
    }

    public Particle getParticle() {
        return particle;
    }

    public Sound getSoundSpawn() {
        return soundSpawn;
    }

    public Sound getSoundUnlock() {
        return soundUnlock;
    }

    public int getUnlockTime() {
        return unlockTime;
    }

    public List<String> getHologramLines() {
        return hologramLines;
    }

    public int getMinItems() {
        return minItems;
    }

    public int getMaxItems() {
        return maxItems;
    }

    public List<dev.luminadrop.guardian.GuardianMob> getGuardians() {
        return guardians;
    }

    public int getDiscordColor() {
        return discordColor;
    }
}
