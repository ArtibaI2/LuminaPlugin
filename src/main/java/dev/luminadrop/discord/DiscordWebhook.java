package dev.luminadrop.discord;

import dev.luminadrop.LuminaDrop;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Asynchronous Discord Webhook sender for Airdrop announcements and claim alerts.
 */
public class DiscordWebhook {

    private final LuminaDrop plugin;

    public DiscordWebhook(LuminaDrop plugin) {
        this.plugin = plugin;
    }

    public void sendDropSpawnEmbed(String tierName, String world, int x, int y, int z, int unlockTime, int colorHex) {
        if (!plugin.getConfig().getBoolean("discord.enabled", false)) return;
        String webhookUrl = plugin.getConfig().getString("discord.webhook-url", "");
        if (webhookUrl.isEmpty() || webhookUrl.contains("YOUR_WEBHOOK_URL")) return;

        plugin.getScheduler().runAsync(() -> {
            try {
                String title = plugin.getConfig().getString("discord.embed-title", "☄️ Глобальное событие: %tier%").replace("%tier%", tierName);
                String desc = "Новый аирдроп упал в мире **" + world + "**!\n" +
                        "📍 **Координаты:** `X: " + x + ", Y: " + y + ", Z: " + z + "`\n" +
                        "⏳ **Разблокировка через:** `" + unlockTime + " сек.`\n" +
                        "⚔️ Спешите забрать сокровища!";

                String payload = """
                        {
                          "username": "%s",
                          "avatar_url": "%s",
                          "embeds": [
                            {
                              "title": "%s",
                              "description": "%s",
                              "color": %d,
                              "footer": {
                                "text": "LuminaDrop Events • Minecraft Server"
                              },
                              "timestamp": "%s"
                            }
                          ]
                        }
                        """.formatted(
                        escapeJson(plugin.getConfig().getString("discord.username", "LuminaDrop")),
                        escapeJson(plugin.getConfig().getString("discord.avatar-url", "https://i.imgur.com/8QxW5Zg.png")),
                        escapeJson(title),
                        escapeJson(desc),
                        colorHex,
                        java.time.Instant.now().toString()
                );

                postJson(webhookUrl, payload);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to send Discord webhook: " + e.getMessage());
            }
        });
    }

    public void sendDropClaimEmbed(String tierName, String playerName, String world, int x, int y, int z) {
        if (!plugin.getConfig().getBoolean("discord.enabled", false)) return;
        String webhookUrl = plugin.getConfig().getString("discord.webhook-url", "");
        if (webhookUrl.isEmpty() || webhookUrl.contains("YOUR_WEBHOOK_URL")) return;

        plugin.getScheduler().runAsync(() -> {
            try {
                String title = "🏆 Аирдроп " + tierName + " захвачен!";
                String desc = "Игрок **" + playerName + "** успешно вскрыл контейнер на координатах `X: " + x + ", Y: " + y + ", Z: " + z + "`!";

                String payload = """
                        {
                          "username": "%s",
                          "avatar_url": "%s",
                          "embeds": [
                            {
                              "title": "%s",
                              "description": "%s",
                              "color": 65280,
                              "footer": {
                                "text": "LuminaDrop Events"
                              },
                              "timestamp": "%s"
                            }
                          ]
                        }
                        """.formatted(
                        escapeJson(plugin.getConfig().getString("discord.username", "LuminaDrop")),
                        escapeJson(plugin.getConfig().getString("discord.avatar-url", "https://i.imgur.com/8QxW5Zg.png")),
                        escapeJson(title),
                        escapeJson(desc),
                        java.time.Instant.now().toString()
                );

                postJson(webhookUrl, payload);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to send claim Discord webhook: " + e.getMessage());
            }
        });
    }

    private void postJson(String webhookUrl, String json) throws Exception {
        URL url = URI.create(webhookUrl).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("User-Agent", "LuminaDrop-Plugin");
        connection.setDoOutput(true);

        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = json.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        connection.getResponseCode();
        connection.disconnect();
    }

    private String escapeJson(String raw) {
        return raw.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
