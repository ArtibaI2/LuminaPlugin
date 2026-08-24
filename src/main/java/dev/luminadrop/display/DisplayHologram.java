package dev.luminadrop.display;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;

import java.util.List;

/**
 * High-performance, zero-lag hologram implementation using Minecraft 1.19.4+ Display Entities.
 */
public class DisplayHologram {

    private final Location location;
    private TextDisplay textDisplay;

    public DisplayHologram(Location location) {
        this.location = location.clone().add(0.5, 1.4, 0.5);
    }

    public void spawn(List<String> rawLines, int remainingSeconds) {
        if (location.getWorld() == null) return;

        remove();

        location.getWorld().spawn(location, TextDisplay.class, display -> {
            this.textDisplay = display;
            display.setBillboard(Display.Billboard.CENTER);
            display.setSeeThrough(false);
            display.setShadowed(true);
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB(0x60, 0x10, 0x10, 0x18));
            updateText(rawLines, remainingSeconds);
        });
    }

    public void updateText(List<String> rawLines, int remainingSeconds) {
        if (textDisplay == null || !textDisplay.isValid()) return;

        MiniMessage mm = MiniMessage.miniMessage();
        Component result = Component.empty();

        for (int i = 0; i < rawLines.size(); i++) {
            String parsedLine = rawLines.get(i).replace("<time>", String.valueOf(remainingSeconds));
            Component lineComponent = mm.deserialize(parsedLine);

            if (i > 0) {
                result = result.append(Component.newline());
            }
            result = result.append(lineComponent);
        }

        textDisplay.text(result);
    }

    public void remove() {
        if (textDisplay != null && textDisplay.isValid()) {
            textDisplay.remove();
            textDisplay = null;
        }
    }

    public boolean isValid() {
        return textDisplay != null && textDisplay.isValid();
    }
}
