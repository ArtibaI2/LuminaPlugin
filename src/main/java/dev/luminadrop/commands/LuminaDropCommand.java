package dev.luminadrop.commands;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.drop.ActiveDrop;
import dev.luminadrop.loot.LootTier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class LuminaDropCommand implements CommandExecutor, TabCompleter {

    private final LuminaDrop plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public LuminaDropCommand(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("luminadrop.admin")) {
            sendMsg(sender, "commands.no-permission");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendMsg(sender, "commands.help");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "reload" -> {
                long start = System.currentTimeMillis();
                plugin.reloadAll();
                long took = System.currentTimeMillis() - start;
                String msg = plugin.getMessages().getString("commands.reload-success", "")
                        .replace("<prefix>", plugin.getMessages().getString("prefix", ""))
                        .replace("<ms>", String.valueOf(took));
                sender.sendMessage(mm.deserialize(msg));
            }
            case "stop" -> {
                int count = plugin.getDropManager().getActiveDrops().size();
                plugin.getDropManager().stopAllDrops();
                String msg = plugin.getMessages().getString("commands.stopped-all", "")
                        .replace("<prefix>", plugin.getMessages().getString("prefix", ""))
                        .replace("<count>", String.valueOf(count));
                sender.sendMessage(mm.deserialize(msg));
            }
            case "time" -> {
                int time = plugin.getDropManager().getTimeUntilNextEvent();
                int minutes = time / 60;
                int seconds = time % 60;
                String formatted = minutes + " мин. " + seconds + " сек.";
                String msg = plugin.getMessages().getString("commands.next-drop-time", "")
                        .replace("<prefix>", plugin.getMessages().getString("prefix", ""))
                        .replace("<time>", formatted);
                sender.sendMessage(mm.deserialize(msg));
            }
            case "list" -> {
                var active = plugin.getDropManager().getActiveDrops();
                if (active.isEmpty()) {
                    sendMsg(sender, "commands.no-active-drops");
                    return true;
                }
                sender.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<gold>Активные аирдропы (" + active.size() + "):</gold>"));
                for (ActiveDrop drop : active) {
                    Location loc = drop.getLocation();
                    String line = "<gray>• " + drop.getTier().getDisplayName() + " <gray>на</gray> <yellow>X: " + loc.getBlockX() + ", Y: " + loc.getBlockY() + ", Z: " + loc.getBlockZ() + "</yellow> (" + (drop.isUnlocked() ? "<green>Разблокирован</green>" : "<red>Заблокирован</red>") + ")</gray>";
                    sender.sendMessage(mm.deserialize(line));
                }
            }
            case "spawn" -> {
                if (args.length < 2) {
                    sender.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<red>Использование: /ldrop spawn <тир> [x] [y] [z]</red>"));
                    return true;
                }
                String tierKey = args[1].toLowerCase();
                LootTier tier = plugin.getDropManager().getTiers().get(tierKey);
                if (tier == null) {
                    String available = String.join(", ", plugin.getDropManager().getTiers().keySet());
                    String msg = plugin.getMessages().getString("commands.unknown-tier", "")
                            .replace("<prefix>", plugin.getMessages().getString("prefix", ""))
                            .replace("<tiers>", available);
                    sender.sendMessage(mm.deserialize(msg));
                    return true;
                }

                Location targetLoc;
                if (args.length >= 5) {
                    try {
                        World world = sender instanceof Player p ? p.getWorld() : Bukkit.getWorlds().get(0);
                        int x = Integer.parseInt(args[2]);
                        int y = Integer.parseInt(args[3]);
                        int z = Integer.parseInt(args[4]);
                        targetLoc = new Location(world, x, y, z);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<red>Неверные координаты!</red>"));
                        return true;
                    }
                } else if (sender instanceof Player p) {
                    targetLoc = p.getLocation().getBlock().getLocation();
                } else {
                    sender.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<red>Консоль должна указать координаты: /ldrop spawn <тир> <x> <y> <z></red>"));
                    return true;
                }

                plugin.getDropManager().spawnDrop(targetLoc, tier);
                String msg = plugin.getMessages().getString("commands.spawn-success", "")
                        .replace("<prefix>", plugin.getMessages().getString("prefix", ""))
                        .replace("<tier>", tier.getDisplayName())
                        .replace("<x>", String.valueOf(targetLoc.getBlockX()))
                        .replace("<y>", String.valueOf(targetLoc.getBlockY()))
                        .replace("<z>", String.valueOf(targetLoc.getBlockZ()));
                sender.sendMessage(mm.deserialize(msg));
            }
            case "menu" -> {
                if (sender instanceof Player p) {
                    plugin.getDropPreviewGUI().openMainMenu(p);
                } else {
                    sender.sendMessage("Команда доступна только игрокам.");
                }
            }
            case "preview" -> {
                if (sender instanceof Player p) {
                    if (args.length < 2) {
                        plugin.getDropPreviewGUI().openMainMenu(p);
                    } else {
                        String tierKey = args[1].toLowerCase();
                        LootTier tier = plugin.getDropManager().getTiers().get(tierKey);
                        if (tier != null) {
                            plugin.getDropPreviewGUI().openTierPreview(p, tier);
                        } else {
                            sender.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<red>Неизвестный тир!</red>"));
                        }
                    }
                } else {
                    sender.sendMessage("Команда доступна только игрокам.");
                }
            }
            case "track" -> {
                if (sender instanceof Player p) {
                    plugin.getCompassTracker().trackNearestDrop(p);
                } else {
                    sender.sendMessage("Команда доступна только игрокам.");
                }
            }
            case "compass" -> {
                if (sender instanceof Player p) {
                    p.getInventory().addItem(plugin.getCompassTracker().createTrackerCompass());
                    p.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<green>Вы получили Компас Аирдропов!</green>"));
                } else {
                    sender.sendMessage("Команда доступна только игрокам.");
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Только игроки могут телепортироваться.");
                    return true;
                }
                if (args.length < 5) return true;
                World world = Bukkit.getWorld(args[1]);
                if (world == null) return true;
                try {
                    int x = Integer.parseInt(args[2]);
                    int y = Integer.parseInt(args[3]);
                    int z = Integer.parseInt(args[4]);
                    player.teleport(new Location(world, x + 0.5, y + 1.0, z + 0.5));
                    player.sendMessage(mm.deserialize(plugin.getMessages().getString("prefix", "") + "<green>Вы телепортировались к аирдропу!</green>"));
                } catch (NumberFormatException ignored) {}
            }
            default -> sendMsg(sender, "commands.help");
        }

        return true;
    }

    private void sendMsg(CommandSender sender, String path) {
        String raw = plugin.getMessages().getString(path, "");
        if (raw.isEmpty()) return;
        String prefix = plugin.getMessages().getString("prefix", "");
        sender.sendMessage(mm.deserialize(raw.replace("<prefix>", prefix)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("luminadrop.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            List<String> subs = List.of("spawn", "stop", "reload", "time", "list", "menu", "preview", "track", "compass", "help");
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("preview"))) {
            return plugin.getDropManager().getTiers().keySet().stream()
                    .filter(t -> t.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }
}
