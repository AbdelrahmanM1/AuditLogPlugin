package me.abdoabk.auditLog.listener;

import me.abdoabk.auditLog.AuditLog;
import me.abdoabk.auditLog.discord.WebhookSender;
import me.abdoabk.auditLog.model.AuditEntry;
import me.abdoabk.auditLog.model.AuditEntry.ActionType;
import org.bukkit.BanList;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StaffActionListener implements Listener {

    private final AuditLog plugin;
    private final WebhookSender webhook;

    private final Map<UUID, String[]> pendingGmChange = new HashMap<>();

    public StaffActionListener(AuditLog plugin) {
        this.plugin  = plugin;
        this.webhook = new WebhookSender(plugin);
    }

    // ── Chat ──────────────────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!plugin.getConfig().getBoolean("log.chat", false)) return;

        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () ->
                log(player.getName(), player.getUniqueId().toString(),
                        "chat", "00000000-0000-0000-0000-000000000000",
                        ActionType.CHAT, event.getMessage(),
                        null, null)
        );
    }

    // ── Gamemode change ───────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGamemodeChange(PlayerGameModeChangeEvent event) {
        if (!plugin.getConfig().getBoolean("log.gamemode", true)) return;

        Player   target = event.getPlayer();
        GameMode before = target.getGameMode();
        GameMode after  = event.getNewGameMode();

        String[] pending  = pendingGmChange.remove(target.getUniqueId());
        String staffName  = pending != null ? pending[0] : target.getName();
        String staffUUID  = pending != null ? pending[1] : target.getUniqueId().toString();

        log(staffName, staffUUID,
                target.getName(), target.getUniqueId().toString(),
                ActionType.GAMEMODE_CHANGE, null,
                before.name(), after.name());
    }

    // ── Player commands ───────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String raw    = event.getMessage();
        String lower  = raw.toLowerCase();
        String[] parts = raw.split("\\s+");

        if (isGamemodeAlias(lower) && parts.length >= 3) {
            Player staff  = event.getPlayer();
            Player target = plugin.getServer().getPlayer(parts[2]);
            if (target != null && !target.equals(staff)) {
                pendingGmChange.put(
                        target.getUniqueId(),
                        new String[]{ staff.getName(), staff.getUniqueId().toString() }
                );
            }
            return;
        }

        if (lower.startsWith("/ban ") && parts.length >= 2) {
            Player staff      = event.getPlayer();
            String targetName = parts[1];
            String reason     = parts.length >= 3
                    ? raw.substring(raw.indexOf(parts[2])) : "Banned by an operator.";
            Player online     = plugin.getServer().getPlayer(targetName);
            String targetUUID = online != null
                    ? online.getUniqueId().toString()
                    : "00000000-0000-0000-0000-000000000000";

            log(staff.getName(), staff.getUniqueId().toString(),
                    targetName, targetUUID,
                    ActionType.BAN, "reason: " + reason, null, null);
            return;
        }

        if ((lower.startsWith("/op ") || lower.startsWith("/deop ")) && parts.length >= 2) {
            boolean isOp      = lower.startsWith("/op ");
            Player staff      = event.getPlayer();
            String targetName = parts[1];
            Player online     = plugin.getServer().getPlayer(targetName);
            String targetUUID = online != null
                    ? online.getUniqueId().toString()
                    : "00000000-0000-0000-0000-000000000000";

            log(staff.getName(), staff.getUniqueId().toString(),
                    targetName, targetUUID,
                    isOp ? ActionType.OP : ActionType.DEOP,
                    null, null, null);
        }
    }

    // ── Console commands ──────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerCommand(ServerCommandEvent event) {
        String raw    = event.getCommand();
        String lower  = raw.toLowerCase();
        String[] parts = raw.split("\\s+", 3);
        if (parts.length < 2) return;

        String targetName = parts[1];
        Player online     = plugin.getServer().getPlayer(targetName);
        String targetUUID = online != null
                ? online.getUniqueId().toString()
                : "00000000-0000-0000-0000-000000000000";

        if (lower.startsWith("ban ")) {
            String reason = parts.length >= 3 ? parts[2] : "Banned by an operator.";
            log("CONSOLE", "00000000-0000-0000-0000-000000000000",
                    targetName, targetUUID,
                    ActionType.BAN, "reason: " + reason, null, null);

        } else if (lower.startsWith("op ")) {
            log("CONSOLE", "00000000-0000-0000-0000-000000000000",
                    targetName, targetUUID,
                    ActionType.OP, null, null, null);

        } else if (lower.startsWith("deop ")) {
            log("CONSOLE", "00000000-0000-0000-0000-000000000000",
                    targetName, targetUUID,
                    ActionType.DEOP, null, null, null);
        }
    }

    // ── Kick ─────────────────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        Player target  = event.getPlayer();
        boolean banned = plugin.getServer()
                .getBanList(BanList.Type.NAME)
                .isBanned(target.getName());
        if (banned) return;

        log("CONSOLE", "00000000-0000-0000-0000-000000000000",
                target.getName(), target.getUniqueId().toString(),
                ActionType.KICK, "reason: " + event.getReason(),
                null, null);
    }

    // ── Teleport ──────────────────────────────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!plugin.getConfig().getBoolean("log.teleport", false)) return;
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.COMMAND) return;

        Player target = event.getPlayer();
        log("SERVER", "00000000-0000-0000-0000-000000000000",
                target.getName(), target.getUniqueId().toString(),
                ActionType.TP, null,
                formatLoc(event.getFrom()),
                event.getTo() != null ? formatLoc(event.getTo()) : "unknown");
    }

    public void logExternal(String staffName, String staffUUID,
                            String targetName, String targetUUID,
                            ActionType action, String detail,
                            String before, String after) {
        log(staffName, staffUUID, targetName, targetUUID, action, detail, before, after);
    }

    private boolean isGamemodeAlias(String lower) {
        return lower.startsWith("/gamemode")
                || lower.startsWith("/gm ")
                || lower.startsWith("/gmc")
                || lower.startsWith("/gms")
                || lower.startsWith("/gma")
                || lower.startsWith("/gmsp");
    }

    private void log(String staffName, String staffUUID,
                     String targetName, String targetUUID,
                     ActionType action, String detail,
                     String before, String after) {
        AuditEntry entry = new AuditEntry(
                staffName, staffUUID, targetName, targetUUID,
                action, detail, before, after);
        plugin.getH2Manager().insert(entry);
        webhook.send(entry);
    }

    private String formatLoc(org.bukkit.Location loc) {
        return loc.getWorld().getName() + " "
                + loc.getBlockX() + ","
                + loc.getBlockY() + ","
                + loc.getBlockZ();
    }
}
