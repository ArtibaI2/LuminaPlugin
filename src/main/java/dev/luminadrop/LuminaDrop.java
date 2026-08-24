package dev.luminadrop;

import dev.luminadrop.commands.LuminaDropCommand;
import dev.luminadrop.drop.DropManager;
import dev.luminadrop.listeners.DropInteractionListener;
import dev.luminadrop.scheduler.UniversalScheduler;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Objects;

public final class LuminaDrop extends JavaPlugin {

    private static LuminaDrop instance;
    private UniversalScheduler scheduler;
    private DropManager dropManager;
    private dev.luminadrop.discord.DiscordWebhook discordWebhook;
    private dev.luminadrop.guardian.GuardianManager guardianManager;
    private dev.luminadrop.gui.DropPreviewGUI dropPreviewGUI;
    private dev.luminadrop.tracker.CompassTracker compassTracker;
    private dev.luminadrop.minigame.LockpickMiniGame lockpickMiniGame;
    private FileConfiguration messagesConfig;

    @Override
    public void onEnable() {
        instance = this;
        long start = System.currentTimeMillis();

        // Print ASCII Banner
        printBanner();

        // Save default configs
        saveDefaultConfig();
        loadMessages();

        // Initialize Universal Scheduler
        this.scheduler = new UniversalScheduler(this);
        getLogger().info("Universal Scheduler initialized (Folia Mode: " + scheduler.isFolia() + ")");

        // Initialize Managers & Systems
        this.discordWebhook = new dev.luminadrop.discord.DiscordWebhook(this);
        this.guardianManager = new dev.luminadrop.guardian.GuardianManager(this);
        this.dropPreviewGUI = new dev.luminadrop.gui.DropPreviewGUI(this);
        this.compassTracker = new dev.luminadrop.tracker.CompassTracker(this);
        this.lockpickMiniGame = new dev.luminadrop.minigame.LockpickMiniGame(this);

        this.dropManager = new DropManager(this);
        this.dropManager.loadTiers();
        this.dropManager.startAutoScheduler();

        // Register Command
        LuminaDropCommand cmd = new LuminaDropCommand(this);
        Objects.requireNonNull(getCommand("luminadrop")).setExecutor(cmd);
        Objects.requireNonNull(getCommand("luminadrop")).setTabCompleter(cmd);

        // Register Listeners
        getServer().getPluginManager().registerEvents(new DropInteractionListener(this), this);

        long took = System.currentTimeMillis() - start;
        getLogger().info("LuminaDrop v" + getDescription().getVersion() + " successfully enabled in " + took + "ms!");
    }

    @Override
    public void onDisable() {
        if (dropManager != null) {
            dropManager.stopAllDrops();
        }
        getLogger().info("LuminaDrop has been disabled. All active drops cleaned up safely.");
    }

    public void reloadAll() {
        reloadConfig();
        loadMessages();
        if (dropManager != null) {
            dropManager.loadTiers();
            dropManager.startAutoScheduler();
        }
    }

    public void loadMessages() {
        File file = new File(getDataFolder(), "messages.yml");
        if (!file.exists()) {
            saveResource("messages.yml", false);
        }
        this.messagesConfig = YamlConfiguration.loadConfiguration(file);
    }

    private void printBanner() {
        getLogger().info("=========================================");
        getLogger().info("   _                       _             ");
        getLogger().info("  | |   _   _ _ __ ___    (_) _ __   __ _ ");
        getLogger().info("  | |  | | | | '_ ` _ \\   | || '_ \\ / _` |");
        getLogger().info("  | |__| |_| | | | | | |  | || | | | (_| |");
        getLogger().info("  |_____\\__,_|_| |_| |_|  |_||_| |_|\\__,_|");
        getLogger().info("          Next-Gen AirDrop & Events       ");
        getLogger().info("=========================================");
    }

    public static LuminaDrop getInstance() {
        return instance;
    }

    public UniversalScheduler getScheduler() {
        return scheduler;
    }

    public DropManager getDropManager() {
        return dropManager;
    }

    public dev.luminadrop.discord.DiscordWebhook getDiscordWebhook() {
        return discordWebhook;
    }

    public dev.luminadrop.guardian.GuardianManager getGuardianManager() {
        return guardianManager;
    }

    public dev.luminadrop.gui.DropPreviewGUI getDropPreviewGUI() {
        return dropPreviewGUI;
    }

    public dev.luminadrop.tracker.CompassTracker getCompassTracker() {
        return compassTracker;
    }

    public dev.luminadrop.minigame.LockpickMiniGame getLockpickMiniGame() {
        return lockpickMiniGame;
    }

    public FileConfiguration getMessages() {
        return messagesConfig;
    }
}
