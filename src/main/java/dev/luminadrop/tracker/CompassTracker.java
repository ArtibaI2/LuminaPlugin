package dev.luminadrop.tracker;

import dev.luminadrop.LuminaDrop;
import dev.luminadrop.drop.ActiveDrop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;

import java.util.Collection;

public class CompassTracker {

    private final LuminaDrop plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public CompassTracker(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    public void trackNearestDrop(Player player) {
        Collection<ActiveDrop> activeDrops = plugin.getDropManager().getActiveDrops();
        if (activeDrops.isEmpty()) {
            player.sendMessage(mm.deserialize(
                    plugin.getMessages().getString("prefix", "") + "<gray>В данный момент нет активных аирдропов для отслеживания.</gray>"
            ));
            return;
        }

        ActiveDrop nearest = null;
        double minDistanceSq = Double.MAX_VALUE;

        for (ActiveDrop drop : activeDrops) {
            if (drop.getLocation().getWorld() != null && drop.getLocation().getWorld().equals(player.getWorld())) {
                double distSq = drop.getLocation().distanceSquared(player.getLocation());
                if (distSq < minDistanceSq) {
                    minDistanceSq = distSq;
                    nearest = drop;
                }
            }
        }

        if (nearest == null) {
            player.sendMessage(mm.deserialize(
                    plugin.getMessages().getString("prefix", "") + "<gray>В вашем текущем мире нет активных аирдропов.</gray>"
            ));
            return;
        }

        Location loc = nearest.getLocation();
        player.setCompassTarget(loc);

        int distance = (int) Math.sqrt(minDistanceSq);
        String msg = plugin.getMessages().getString("prefix", "") +
                "<gray>Компас настроен на </gray>" + nearest.getTier().getDisplayName() +
                " <gray>(Дистанция: <yellow>" + distance + " блоков</yellow>)</gray>";

        player.sendMessage(mm.deserialize(msg));
        player.sendActionBar(mm.deserialize("<gold>📍 Направление на аирдроп:</gold> <yellow>" + distance + "м</yellow>"));
    }

    public ItemStack createTrackerCompass() {
        ItemStack compass = new ItemStack(Material.COMPASS);
        CompassMeta meta = (CompassMeta) compass.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<gradient:#ff6a00:#ee0979><b>Компас Аирдропов</b></gradient>"));
            meta.lore(java.util.List.of(
                    mm.deserialize("<gray>Нажмите ПКМ, чтобы навести компас</gray>"),
                    mm.deserialize("<gray>на ближайший активный аирдроп.</gray>")
            ));
            compass.setItemMeta(meta);
        }
        return compass;
    }
}
