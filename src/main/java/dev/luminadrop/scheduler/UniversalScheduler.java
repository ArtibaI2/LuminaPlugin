package dev.luminadrop.scheduler;

import dev.luminadrop.LuminaDrop;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Universal Scheduler providing seamless compatibility across
 * Folia (Regionized Multi-threading) and standard Paper/Spigot (Single Main Thread).
 */
public class UniversalScheduler {

    private final LuminaDrop plugin;
    private final boolean isFolia;

    public UniversalScheduler(LuminaDrop plugin) {
        this.plugin = plugin;
        this.isFolia = checkFolia();
    }

    private boolean checkFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public boolean isFolia() {
        return isFolia;
    }

    /**
     * Runs a repeating task globally (every periodTicks).
     */
    public TaskWrapper runTimer(Runnable task, long delayTicks, long periodTicks) {
        if (isFolia) {
            long delayMs = delayTicks * 50;
            long periodMs = periodTicks * 50;
            var scheduled = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, (t) -> task.run(), delayMs, periodMs, TimeUnit.MILLISECONDS);
            return () -> scheduled.cancel();
        } else {
            var bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
            return bukkitTask::cancel;
        }
    }

    /**
     * Runs a task synchronously bound to a specific world location (Crucial for Folia region safety).
     */
    public void runAtLocation(Location location, Runnable task) {
        if (isFolia) {
            Bukkit.getRegionScheduler().execute(plugin, location, task);
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    /**
     * Runs a repeating task bound to a specific region/location.
     */
    public TaskWrapper runTimerAtLocation(Location location, Runnable task, long delayTicks, long periodTicks) {
        if (isFolia) {
            var scheduled = Bukkit.getRegionScheduler().runAtFixedRate(plugin, location, (t) -> task.run(), Math.max(1, delayTicks), Math.max(1, periodTicks));
            return () -> scheduled.cancel();
        } else {
            var bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
            return bukkitTask::cancel;
        }
    }

    /**
     * Runs an async task.
     */
    public void runAsync(Runnable task) {
        if (isFolia) {
            Bukkit.getAsyncScheduler().runNow(plugin, (t) -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        }
    }

    public interface TaskWrapper {
        void cancel();
    }
}
