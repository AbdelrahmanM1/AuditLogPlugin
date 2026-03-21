package me.abdoabk.auditLog.discord;

import me.abdoabk.auditLog.AuditLog;
import me.abdoabk.auditLog.model.AuditEntry;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

public class WebhookSender {

    private final AuditLog plugin;

    public WebhookSender(AuditLog plugin) {
        this.plugin = plugin;
    }

    public void send(AuditEntry entry) {
        String webhookUrl = plugin.getConfig().getString("discord.webhook-url", "");
        if (webhookUrl.isEmpty()) return;

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String payload = buildPayload(entry);
                URL url = new URL(webhookUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code != 204 && code != 200) {
                    plugin.getLogger().warning("Discord webhook returned HTTP " + code);
                }
                conn.disconnect();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to send Discord webhook: " + e.getMessage());
            }
        });
    }

    private String buildPayload(AuditEntry entry) {
        String before = entry.getBeforeState() != null ? entry.getBeforeState() : "N/A";
        String after  = entry.getAfterState()  != null ? entry.getAfterState()  : "N/A";
        String detail = entry.getDetail()      != null ? entry.getDetail()       : "N/A";
        int color     = entry.getAction().getDiscordColor();
        String iso    = Instant.ofEpochSecond(entry.getTimestamp()).toString();

        // Chat entries: show message prominently, skip useless before/after fields
        if (entry.getAction() == AuditEntry.ActionType.CHAT) {
            return """
                {
                  "embeds": [{
                    "title": "💬 CHAT",
                    "color": %d,
                    "fields": [
                      { "name": "Player", "value": "`%s`", "inline": true },
                      { "name": "Message", "value": "%s", "inline": false }
                    ],
                    "footer": { "text": "AuditLog by 3bdoabk" },
                    "timestamp": "%s"
                  }]
                }
                """.formatted(
                    color,
                    escape(entry.getStaffName()),
                    escape(detail),
                    iso
            );
        }

        return """
            {
              "embeds": [{
                "title": "%s",
                "color": %d,
                "fields": [
                  { "name": "Staff",   "value": "`%s`", "inline": true },
                  { "name": "Target",  "value": "`%s`", "inline": true },
                  { "name": "Detail",  "value": "%s",   "inline": false },
                  { "name": "Before",  "value": "%s",   "inline": true },
                  { "name": "After",   "value": "%s",   "inline": true }
                ],
                "footer": { "text": "AuditLog • %s" },
                "timestamp": "%s"
              }]
            }
            """.formatted(
                entry.getAction().name(),
                color,
                escape(entry.getStaffName()),
                escape(entry.getTargetName()),
                escape(detail),
                escape(before),
                escape(after),
                "AuditLog by 3bdoabk",
                iso
        );
    }

    private String escape(String s) {
        if (s == null) return "N/A";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
