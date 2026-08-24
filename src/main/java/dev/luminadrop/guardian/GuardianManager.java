package dev.luminadrop.guardian;

import dev.luminadrop.LuminaDrop;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GuardianManager {

    private final LuminaDrop plugin;
    private final Map<UUID, List<LivingEntity>> dropGuardians;

    public GuardianManager(LuminaDrop plugin) {
        this.plugin = plugin;
        this.dropGuardians = new ConcurrentHashMap<>();
    }

    public void spawnGuardiansForDrop(UUID dropId, Location location, List<GuardianMob> guardians) {
        if (guardians == null || guardians.isEmpty()) return;

        List<LivingEntity> spawned = new ArrayList<>();
        double angleStep = (2 * Math.PI) / guardians.size();
        double radius = 3.0;

        for (int i = 0; i < guardians.size(); i++) {
            double angle = i * angleStep;
            double offsetX = Math.cos(angle) * radius;
            double offsetZ = Math.sin(angle) * radius;
            Location spawnLoc = location.clone().add(offsetX, 0.5, offsetZ);

            LivingEntity mob = guardians.get(i).spawn(spawnLoc);
            if (mob != null) {
                spawned.add(mob);
            }
        }

        dropGuardians.put(dropId, spawned);
    }

    public void clearGuardians(UUID dropId) {
        List<LivingEntity> mobs = dropGuardians.remove(dropId);
        if (mobs != null) {
            for (LivingEntity mob : mobs) {
                if (mob.isValid()) {
                    mob.remove();
                }
            }
        }
    }
}
