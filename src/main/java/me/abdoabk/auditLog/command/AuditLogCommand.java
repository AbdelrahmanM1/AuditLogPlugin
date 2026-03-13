package me.abdoabk.auditLog.command;

import me.abdoabk.auditLog.AuditLog;
import me.abdoabk.auditLog.model.AuditEntry;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class AuditLogCommand implements CommandExecutor, TabCompleter {

    private final AuditLog plugin;
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public AuditLogCommand(AuditLog plugin) {
        this.plugin = plugin;
    }

    /*
     * Usage:
     *   /auditlog                             → last 10 entries (no help)
     *   /auditlog help                        → show help
     *   /auditlog target <name>               → filter by target player
     *   /auditlog staff  <name>               → filter by staff name
     *   /auditlog action <BAN|KICK|...>       → filter by action type
     *   /auditlog limit  <n>                  → change result count
     *
     * Flags can be combined:
     *   /auditlog target Steve action BAN limit 5
     */
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("auditlog.view")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission.");
            return true;
        }

        // /auditlog help
        if (args.length == 1 && args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        // Validate: a flag keyword with no following value is a user mistake
        // e.g. "/auditlog staff" (missing name) → show help
        String[] FLAGS = { "target", "staff", "action", "limit" };
        if (args.length == 1) {
            for (String flag : FLAGS) {
                if (args[0].equalsIgnoreCase(flag)) {
                    sender.sendMessage(ChatColor.RED + "Usage: /auditlog " + flag + " <value>");
                    sendHelp(sender);
                    return true;
                }
            }
        }

        // Parse flags
        String targetName = null;
        String staffName  = null;
        String action     = null;
        int    limit      = plugin.getConfig().getInt("query.default-limit", 10);

        for (int i = 0; i + 1 < args.length; i++) {
            switch (args[i].toLowerCase()) {
                case "target" -> targetName = args[i + 1];
                case "staff"  -> staffName  = args[i + 1];
                case "action" -> action     = args[i + 1].toUpperCase();
                case "limit"  -> {
                    try { limit = Math.max(1, Math.min(100, Integer.parseInt(args[i + 1]))); }
                    catch (NumberFormatException ignored) {
                        sender.sendMessage(ChatColor.RED + "Invalid limit value: " + args[i + 1]);
                        return true;
                    }
                }
            }
        }

        // Validate action type if provided
        if (action != null) {
            try {
                AuditEntry.ActionType.valueOf(action);
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Unknown action type: " + action);
                sender.sendMessage(ChatColor.GRAY + "Valid types: " +
                        String.join(", ", Arrays.stream(AuditEntry.ActionType.values())
                                .map(Enum::name).toArray(String[]::new)));
                return true;
            }
        }

        List<AuditEntry> entries = plugin.getH2Manager().query(targetName, staffName, action, limit);

        if (entries.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "No audit entries found.");
            return true;
        }

        sender.sendMessage(ChatColor.DARK_GRAY + "━━━━━━━━━━ "
                + ChatColor.GOLD + "AuditLog"
                + ChatColor.DARK_GRAY + " ━━━━━━━━━━");

        for (AuditEntry e : entries) {
            String time = FMT.format(Instant.ofEpochSecond(e.getTimestamp()));

            ChatColor actionColor = switch (e.getAction().getSeverity()) {
                case 3 -> ChatColor.RED;
                case 2 -> ChatColor.GOLD;
                default -> ChatColor.GREEN;
            };

            sender.sendMessage(
                    ChatColor.GRAY    + "[" + time + "] "
                            + actionColor     + e.getAction().name() + " "
                            + ChatColor.WHITE + e.getTargetName()
                            + ChatColor.GRAY  + " by "
                            + ChatColor.AQUA  + e.getStaffName()
            );

            if (e.getDetail() != null && !e.getDetail().isEmpty()) {
                sender.sendMessage(ChatColor.DARK_GRAY + "  Detail: " + ChatColor.WHITE + e.getDetail());
            }
            if (e.getBeforeState() != null && e.getAfterState() != null) {
                sender.sendMessage(
                        ChatColor.DARK_GRAY + "  "
                                + ChatColor.GRAY + e.getBeforeState()
                                + ChatColor.DARK_GRAY + " → "
                                + ChatColor.WHITE + e.getAfterState()
                );
            }
        }

        sender.sendMessage(ChatColor.DARK_GRAY + "Showing " + entries.size() + " entr"
                + (entries.size() == 1 ? "y." : "ies."));
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "── AuditLog help ──");
        sender.sendMessage(ChatColor.YELLOW + "/auditlog"
                + ChatColor.GRAY  + " — last 10 entries");
        sender.sendMessage(ChatColor.YELLOW + "/auditlog target <name>"
                + ChatColor.GRAY  + " — filter by target");
        sender.sendMessage(ChatColor.YELLOW + "/auditlog staff <name>"
                + ChatColor.GRAY  + " — filter by staff");
        sender.sendMessage(ChatColor.YELLOW + "/auditlog action <type>"
                + ChatColor.GRAY  + " — filter by action type");
        sender.sendMessage(ChatColor.YELLOW + "/auditlog limit <n>"
                + ChatColor.GRAY  + " — change result count");
        sender.sendMessage(ChatColor.GRAY + "Flags can be combined, e.g.:");
        sender.sendMessage(ChatColor.DARK_GRAY + "  /auditlog target Steve action BAN limit 5");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("target", "staff", "action", "limit", "help");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("action")) {
            return Arrays.stream(AuditEntry.ActionType.values())
                    .map(Enum::name).toList();
        }
        return List.of();
    }
}