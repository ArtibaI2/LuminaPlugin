package dev.luminadrop.drop;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.display.DisplayHologram;
import dev.luminadrop.loot.LootTier;
import dev.luminadrop.scheduler.UniversalScheduler;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class ActiveDrop {

    private final UUID id;
    private final LuminaDrop plugin;
    private final Location location;
    private final LootTier tier;
    private final DisplayHologram hologram;
    private final Inventory sharedInventory;
    private final AtomicInteger remainingUnlock;
    private final AtomicInteger remainingDespawn;
    private final int totalUnlockTime;
    private BossBar bossBar;
    private boolean unlocked;
    private boolean claimed;
    private UniversalScheduler.TaskWrapper activeTask;

    public ActiveDrop(LuminaDrop plugin, Location location, LootTier tier) {
        this.id = UUID.randomUUID();
        this.plugin = plugin;
        this.location = location;
        this.tier = tier;
        this.hologram = new DisplayHologram(location);
        this.totalUnlockTime = Math.max(1, tier.getUnlockTime());
        this.remainingUnlock = new AtomicInteger(tier.getUnlockTime());
        this.remainingDespawn = new AtomicInteger(plugin.getConfig().getInt("mechanics.despawn-time", 600));
        this.unlocked = false;
        this.claimed = false;

        // Create independent shared loot container (Works for EnderChest, Barrels, Normal Chests)
        this.sharedInventory = Bukkit.createInventory(null, 27, MiniMessage.miniMessage().deserialize(tier.getDisplayName()));
    }

    public void spawn() {
        World world = location.getWorld();
        if (world == null) return;

        // Place block visually
        Block block = location.getBlock();
        block.setType(tier.getChestType());

        // Fill shared inventory with loot
        sharedInventory.clear();
        List<ItemStack> items = tier.generateLoot();
        for (ItemStack item : items) {
            int slot = ThreadLocalRandom.current().nextInt(sharedInventory.getSize());
            sharedInventory.setItem(slot, item);
        }

        // Spawn Display Hologram
        hologram.spawn(tier.getHologramLines(), remainingUnlock.get());

        // Spawn Boss Guardians if configured for this tier
        if (!tier.getGuardians().isEmpty()) {
            plugin.getGuardianManager().spawnGuardiansForDrop(id, location, tier.getGuardians());
        }

        // Initialize and show Adventure BossBar to all players in world
        BossBar.Color bbColor = switch (tier.getId().toLowerCase()) {
            case "rare" -> BossBar.Color.BLUE;
            case "mythic" -> BossBar.Color.PINK;
            case "celestial" -> BossBar.Color.YELLOW;
            default -> BossBar.Color.GREEN;
        };

        this.bossBar = BossBar.bossBar(
                getBossBarTitle(remainingUnlock.get()),
                1.0f,
                bbColor,
                BossBar.Overlay.PROGRESS
        );

        for (Player p : world.getPlayers()) {
            p.showBossBar(bossBar);
        }

        // Play landing sound & particle impact
        world.playSound(location, tier.getSoundSpawn(), 3.0f, 1.0f);
        world.spawnParticle(Particle.EXPLOSION_LARGE, location.clone().add(0.5, 0.5, 0.5), 2, 0.2, 0.2, 0.2, 0.0);

        // Send Discord Webhook announcement
        plugin.getDiscordWebhook().sendDropSpawnEmbed(
                tier.getDisplayName(),
                world.getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                tier.getUnlockTime(),
                tier.getDiscordColor()
        );

        // Start repeating tick loop
        startTickLoop();
    }

    private Component getBossBarTitle(int secondsLeft) {
        String msg = tier.getDisplayName() + " <gray>• Разблокировка:</gray> <gold><b>" + secondsLeft + "с</b></gold> <gray>[X: " + location.getBlockX() + ", Y: " + location.getBlockY() + ", Z: " + location.getBlockZ() + "]</gray>";
        return MiniMessage.miniMessage().deserialize(msg);
    }

    private void startTickLoop() {
        this.activeTask = plugin.getScheduler().runTimerAtLocation(location, () -> {
            World world = location.getWorld();
            if (world == null) {
                destroy();
                return;
            }

            // Spawn beacon particles & circle base
            Location center = location.clone().add(0.5, 1.0, 0.5);
            for (double y = 0; y < 25; y += 1.5) {
                world.spawnParticle(tier.getParticle(), center.clone().add(0, y, 0), 1, 0.05, 0.05, 0.05, 0.0);
            }

            // Ground circle indicator
            for (int deg = 0; deg < 360; deg += 30) {
                double rad = Math.toRadians(deg);
                world.spawnParticle(tier.getParticle(), center.clone().add(Math.cos(rad) * 2.5, 0.1, Math.sin(rad) * 2.5), 1, 0, 0, 0, 0);
            }

            // Update BossBar visibility
            if (bossBar != null) {
                for (Player p : world.getPlayers()) {
                    p.showBossBar(bossBar);
                }
            }

            // Handle unlock countdown
            if (!unlocked) {
                int timeLeft = remainingUnlock.decrementAndGet();
                hologram.updateText(tier.getHologramLines(), Math.max(0, timeLeft));

                if (bossBar != null) {
                    float progress = Math.max(0.0f, Math.min(1.0f, (float) timeLeft / totalUnlockTime));
                    bossBar.progress(progress);
                    bossBar.name(getBossBarTitle(Math.max(0, timeLeft)));
                }

                if (timeLeft <= 0) {
                    unlock();
                }
            } else {
                // Despawn countdown if not claimed
                int despawnLeft = remainingDespawn.decrementAndGet();
                if (despawnLeft <= 0) {
                    plugin.getDropManager().broadcast("announcements.despawned", this, null);
                    destroy();
                }
            }
        }, 20L, 20L);
    }

    public void unlock() {
        this.unlocked = true;
        World world = location.getWorld();
        if (world != null) {
            world.playSound(location, tier.getSoundUnlock(), 2.5f, 1.2f);
            world.spawnParticle(Particle.FIREWORKS_SPARK, location.clone().add(0.5, 1.0, 0.5), 30, 0.5, 0.5, 0.5, 0.1);
        }

        if (bossBar != null) {
            bossBar.progress(0.0f);
            bossBar.color(BossBar.Color.WHITE);
            bossBar.name(MiniMessage.miniMessage().deserialize(tier.getDisplayName() + " <green><b>РАЗБЛОКИРОВАН!</b></green> <gray>[X: " + location.getBlockX() + ", Y: " + location.getBlockY() + ", Z: " + location.getBlockZ() + "]</gray>"));
        }

        plugin.getDropManager().broadcast("announcements.unlocked", this, null);
    }

    public void claim(Player player) {
        if (claimed) return;
        this.claimed = true;

        World world = location.getWorld();
        if (world != null && plugin.getConfig().getBoolean("mechanics.fireworks-on-claim", true)) {
            Firework fw = world.spawn(location.clone().add(0.5, 1.5, 0.5), Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .withColor(Color.ORANGE, Color.YELLOW, Color.RED)
                    .withFade(Color.WHITE)
                    .withTrail()
                    .withFlicker()
                    .build());
            meta.setPower(1);
            fw.setFireworkMeta(meta);
        }

        plugin.getDropManager().broadcast("announcements.claimed", this, player);

        // Send Discord claim notification
        if (world != null) {
            plugin.getDiscordWebhook().sendDropClaimEmbed(
                    tier.getDisplayName(),
                    player.getName(),
                    world.getName(),
                    location.getBlockX(),
                    location.getBlockY(),
                    location.getBlockZ()
            );
        }
    }

    public void checkAutoRemove() {
        boolean isEmpty = Arrays.stream(sharedInventory.getContents()).allMatch(Objects::isNull);
        if (isEmpty && plugin.getConfig().getBoolean("mechanics.auto-remove-on-empty", true)) {
            destroy();
        }
    }

    public void destroy() {
        if (activeTask != null) {
            activeTask.cancel();
        }

        // Hide and clear BossBar
        if (bossBar != null) {
            if (location.getWorld() != null) {
                for (Player p : location.getWorld().getPlayers()) {
                    p.hideBossBar(bossBar);
                }
            }
            bossBar = null;
        }

        hologram.remove();
        plugin.getGuardianManager().clearGuardians(id);

        // Safely clear block
        if (location.getWorld() != null) {
            Block block = location.getBlock();
            if (block.getType() == tier.getChestType()) {
                block.setType(Material.AIR);
            }
        }

        plugin.getDropManager().removeActiveDrop(this);
    }

    public UUID getId() {
        return id;
    }

    public Location getLocation() {
        return location;
    }

    public LootTier getTier() {
        return tier;
    }

    public Inventory getSharedInventory() {
        return sharedInventory;
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public boolean isClaimed() {
        return claimed;
    }
}
