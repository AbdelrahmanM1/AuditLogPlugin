package me.abdoabk.auditLog.model;

import java.time.Instant;

public class AuditEntry {

    private final String staffName;
    private final String staffUUID;
    private final String targetName;
    private final String targetUUID;
    private final ActionType action;
    private final String detail;       // e.g. "reason: griefing" or "item: diamond x64"
    private final String beforeState;  // snapshot before action
    private final String afterState;   // snapshot after action
    private final long timestamp;

    public enum ActionType {
        BAN, KICK, MUTE, UNMUTE, GIVE_ITEM, GAMEMODE_CHANGE, TP, OP, DEOP, OTHER;

        public int getSeverity() {
            return switch (this) {
                case BAN -> 3;
                case KICK, MUTE, OP, DEOP -> 2;
                default -> 1;
            };
        }

        // Severity: 1=green, 2=orange, 3=red — used for Discord embed color
        public int getDiscordColor() {
            return switch (getSeverity()) {
                case 3 -> 0xE74C3C;  // red
                case 2 -> 0xE67E22;  // orange
                default -> 0x2ECC71; // green
            };
        }
    }

    public AuditEntry(String staffName, String staffUUID,
                      String targetName, String targetUUID,
                      ActionType action, String detail,
                      String beforeState, String afterState) {
        this.staffName   = staffName;
        this.staffUUID   = staffUUID;
        this.targetName  = targetName;
        this.targetUUID  = targetUUID;
        this.action      = action;
        this.detail      = detail;
        this.beforeState = beforeState;
        this.afterState  = afterState;
        this.timestamp   = Instant.now().getEpochSecond();
    }

    
    public String getStaffName()   { return staffName; }
    public String getStaffUUID()   { return staffUUID; }
    public String getTargetName()  { return targetName; }
    public String getTargetUUID()  { return targetUUID; }
    public ActionType getAction()  { return action; }
    public String getDetail()      { return detail; }
    public String getBeforeState() { return beforeState; }
    public String getAfterState()  { return afterState; }
    public long getTimestamp()     { return timestamp; }
}