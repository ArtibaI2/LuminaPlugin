package dev.luminadrop.drop;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.loot.LootItem;
import dev.luminadrop.loot.LootTier;
import dev.luminadrop.scheduler.UniversalScheduler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class DropManager {

    private final LuminaDrop plugin;
    private final Map<String, LootTier> tiers;
    private final Map<UUID, ActiveDrop> activeDrops;
    private final Map<Location, ActiveDrop> activeDropsByLoc;
    private final AtomicInteger autoEventTimer;
    private UniversalScheduler.TaskWrapper autoEventTask;

    public DropManager(LuminaDrop plugin) {
        this.plugin = plugin;
        this.tiers = new HashMap<>();
        this.activeDrops = new ConcurrentHashMap<>();
        this.activeDropsByLoc = new ConcurrentHashMap<>();
        this.autoEventTimer = new AtomicInteger(plugin.getConfig().getInt("auto-event.interval", 1800));
    }

    public void loadTiers() {
        tiers.clear();
        File file = new File(plugin.getDataFolder(), "drops.yml");
        if (!file.exists()) {
            plugin.saveResource("drops.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("tiers");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection tierSec = section.getConfigurationSection(key);
            if (tierSec == null) continue;

            String displayName = tierSec.getString("display-name", key);
            Material chestType = Material.matchMaterial(tierSec.getString("chest-type", "CHEST"));
            Particle particle;
            try {
                particle = Particle.valueOf(tierSec.getString("particle", "VILLAGER_HAPPY"));
            } catch (Exception e) {
                particle = Particle.VILLAGER_HAPPY;
            }

            Sound soundSpawn;
            try {
                soundSpawn = Sound.valueOf(tierSec.getString("sound-spawn", "ENTITY_PLAYER_LEVELUP"));
            } catch (Exception e) {
                soundSpawn = Sound.ENTITY_PLAYER_LEVELUP;
            }

            Sound soundUnlock;
            try {
                soundUnlock = Sound.valueOf(tierSec.getString("sound-unlock", "BLOCK_CHEST_OPEN"));
            } catch (Exception e) {
                soundUnlock = Sound.BLOCK_CHEST_OPEN;
            }

            int unlockTime = tierSec.getInt("unlock-time", 30);
            List<String> hologram = tierSec.getStringList("hologram-lines");
            int minItems = tierSec.getInt("min-items", 3);
            int maxItems = tierSec.getInt("max-items", 6);
            int discordColor = tierSec.getInt("discord-color", 16750848);

            List<dev.luminadrop.guardian.GuardianMob> guardians = new ArrayList<>();
            List<Map<?, ?>> rawGuardians = tierSec.getMapList("guardians");
            for (Map<?, ?> gRaw : rawGuardians) {
                String typeStr = (String) gRaw.get("type");
                org.bukkit.entity.EntityType eType = org.bukkit.entity.EntityType.WITHER_SKELETON;
                try {
                    if (typeStr != null) eType = org.bukkit.entity.EntityType.valueOf(typeStr);
                } catch (Exception ignored) {}

                String name = (String) gRaw.get("name");
                double health = gRaw.containsKey("health") ? Double.parseDouble(String.valueOf(gRaw.get("health"))) : 50.0;
                String helmStr = gRaw.containsKey("helmet") ? (String) gRaw.get("helmet") : "AIR";
                String chestStr = gRaw.containsKey("chestplate") ? (String) gRaw.get("chestplate") : "AIR";
                String legStr = gRaw.containsKey("leggings") ? (String) gRaw.get("leggings") : "AIR";
                String bootStr = gRaw.containsKey("boots") ? (String) gRaw.get("boots") : "AIR";
                String weaponStr = gRaw.containsKey("weapon") ? (String) gRaw.get("weapon") : "AIR";

                Material helmet = Material.matchMaterial(helmStr != null ? helmStr : "AIR");
                Material chest = Material.matchMaterial(chestStr != null ? chestStr : "AIR");
                Material legs = Material.matchMaterial(legStr != null ? legStr : "AIR");
                Material boots = Material.matchMaterial(bootStr != null ? bootStr : "AIR");
                Material weapon = Material.matchMaterial(weaponStr != null ? weaponStr : "AIR");

                guardians.add(new dev.luminadrop.guardian.GuardianMob(eType, name, health, helmet, chest, legs, boots, weapon));
            }

            List<LootItem> lootList = new ArrayList<>();
            List<Map<?, ?>> rawLoot = tierSec.getMapList("loot");
            for (Map<?, ?> raw : rawLoot) {
                String matStr = (String) raw.get("material");
                if (matStr == null) continue;
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) continue;

                int minAmt = raw.containsKey("amount-min") ? (Integer) raw.get("amount-min") : 1;
                int maxAmt = raw.containsKey("amount-max") ? (Integer) raw.get("amount-max") : minAmt;
                double chance = raw.containsKey("chance") ? Double.parseDouble(String.valueOf(raw.get("chance"))) : 100.0;
                String name = (String) raw.get("name");
                @SuppressWarnings("unchecked")
                List<String> lore = (List<String>) raw.get("lore");
                @SuppressWarnings("unchecked")
                Map<String, Integer> enchants = (Map<String, Integer>) raw.get("enchants");

                lootList.add(new LootItem(mat, minAmt, maxAmt, chance, name, lore, enchants));
            }

            LootTier tier = new LootTier(key, displayName, chestType, particle, soundSpawn, soundUnlock, unlockTime, hologram, minItems, maxItems, lootList, guardians, discordColor);
            tiers.put(key.toLowerCase(), tier);
        }

        plugin.getLogger().info("Loaded " + tiers.size() + " airdrop loot tiers.");
    }

    public void startAutoScheduler() {
        if (autoEventTask != null) {
            autoEventTask.cancel();
        }

        if (!plugin.getConfig().getBoolean("auto-event.enabled", true)) {
            return;
        }

        int interval = plugin.getConfig().getInt("auto-event.interval", 1800);
        autoEventTimer.set(interval);
        List<Integer> warnings = plugin.getConfig().getIntegerList("auto-event.broadcast-warnings");

        this.autoEventTask = plugin.getScheduler().runTimer(() -> {
            int online = Bukkit.getOnlinePlayers().size();
            int minPlayers = plugin.getConfig().getInt("auto-event.min-players", 1);
            if (online < minPlayers) return;

            int current = autoEventTimer.decrementAndGet();

            if (warnings.contains(current)) {
                String randomTierKey = getRandomTierKey();
                LootTier tier = tiers.get(randomTierKey);
                if (tier != null) {
                    broadcastWarning(tier, current);
                }
            }

            if (current <= 0) {
                autoEventTimer.set(interval);
                spawnRandomAutoDrop();
            }
        }, 20L, 20L);
    }

    public String getRandomTierKey() {
        ConfigurationSection weights = plugin.getConfig().getConfigurationSection("auto-event.tiers");
        if (weights == null || weights.getKeys(false).isEmpty()) {
            return tiers.keySet().iterator().next();
        }

        int totalWeight = 0;
        for (String key : weights.getKeys(false)) {
            totalWeight += weights.getInt(key, 10);
        }

        int randomVal = ThreadLocalRandom.current().nextInt(Math.max(1, totalWeight));
        int currentWeight = 0;

        for (String key : weights.getKeys(false)) {
            currentWeight += weights.getInt(key, 10);
            if (randomVal < currentWeight) {
                return key.toLowerCase();
            }
        }
        return weights.getKeys(false).iterator().next().toLowerCase();
    }

    public void spawnRandomAutoDrop() {
        String tierKey = getRandomTierKey();
        LootTier tier = tiers.get(tierKey);
        if (tier == null) return;

        List<String> worlds = plugin.getConfig().getStringList("spawn-location.allowed-worlds");
        if (worlds.isEmpty()) worlds = List.of("world");

        String worldName = worlds.get(ThreadLocalRandom.current().nextInt(worlds.size()));
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        int minR = plugin.getConfig().getInt("spawn-location.min-radius", 100);
        int maxR = plugin.getConfig().getInt("spawn-location.max-radius", 1500);

        int angle = ThreadLocalRandom.current().nextInt(360);
        int distance = ThreadLocalRandom.current().nextInt(minR, maxR + 1);
        int x = (int) (Math.cos(Math.toRadians(angle)) * distance);
        int z = (int) (Math.sin(Math.toRadians(angle)) * distance);

        Location loc = findSafeSurfaceLocation(world, x, z);
        if (loc != null) {
            spawnDrop(loc, tier);
        }
    }

    public Location findSafeSurfaceLocation(World world, int x, int z) {
        int highestY = world.getHighestBlockYAt(x, z);
        Location loc = new Location(world, x, highestY, z);
        Block block = loc.getBlock();

        boolean avoidLiquids = plugin.getConfig().getBoolean("spawn-location.avoid-liquids", true);
        if (avoidLiquids && (block.isLiquid() || block.getType() == Material.WATER || block.getType() == Material.LAVA)) {
            return null;
        }

        return loc.add(0, 1, 0);
    }

    public ActiveDrop spawnDrop(Location location, LootTier tier) {
        ActiveDrop drop = new ActiveDrop(plugin, location, tier);
        activeDrops.put(drop.getId(), drop);
        activeDropsByLoc.put(location.getBlock().getLocation(), drop);

        plugin.getScheduler().runAtLocation(location, drop::spawn);
        broadcast("announcements.spawned", drop, null);
        return drop;
    }

    public void broadcast(String path, ActiveDrop drop, Player player) {
        String raw = plugin.getMessages().getString(path, "");
        if (raw.isEmpty()) return;

        String tierName = drop != null ? drop.getTier().getDisplayName() : "";
        int time = drop != null ? drop.getTier().getUnlockTime() : 0;
        String world = drop != null && drop.getLocation().getWorld() != null ? drop.getLocation().getWorld().getName() : "world";
        int x = drop != null ? drop.getLocation().getBlockX() : 0;
        int y = drop != null ? drop.getLocation().getBlockY() : 0;
        int z = drop != null ? drop.getLocation().getBlockZ() : 0;
        String prefix = plugin.getMessages().getString("prefix", "");

        String message = raw
                .replace("<prefix>", prefix)
                .replace("<tier>", tierName)
                .replace("<time>", String.valueOf(time))
                .replace("<world>", world)
                .replace("<x>", String.valueOf(x))
                .replace("<y>", String.valueOf(y))
                .replace("<z>", String.valueOf(z))
                .replace("<player>", player != null ? player.getName() : "");

        MiniMessage mm = MiniMessage.miniMessage();
        Component component = mm.deserialize(message);
        Bukkit.broadcast(component);
    }

    public void broadcastWarning(LootTier tier, int secondsLeft) {
        String raw = plugin.getMessages().getString("announcements.warning", "");
        if (raw.isEmpty()) return;

        String prefix = plugin.getMessages().getString("prefix", "");
        String message = raw
                .replace("<prefix>", prefix)
                .replace("<tier>", tier.getDisplayName())
                .replace("<time>", String.valueOf(secondsLeft));

        MiniMessage mm = MiniMessage.miniMessage();
        Bukkit.broadcast(mm.deserialize(message));
    }

    public void removeActiveDrop(ActiveDrop drop) {
        activeDrops.remove(drop.getId());
        activeDropsByLoc.remove(drop.getLocation().getBlock().getLocation());
    }

    public void stopAllDrops() {
        for (ActiveDrop drop : new ArrayList<>(activeDrops.values())) {
            drop.destroy();
        }
        activeDrops.clear();
        activeDropsByLoc.clear();
    }

    public ActiveDrop getDropAtLocation(Location loc) {
        return activeDropsByLoc.get(loc.getBlock().getLocation());
    }

    public Map<String, LootTier> getTiers() {
        return tiers;
    }

    public Collection<ActiveDrop> getActiveDrops() {
        return activeDrops.values();
    }

    public int getTimeUntilNextEvent() {
        return autoEventTimer.get();
    }
}
