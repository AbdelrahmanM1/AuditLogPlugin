package me.abdoabk.auditLog.storage;

import me.abdoabk.auditLog.AuditLog;
import me.abdoabk.auditLog.model.AuditEntry;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class H2Manager {

    private final AuditLog plugin;
    private Connection connection;

    public H2Manager(AuditLog plugin) {
        this.plugin = plugin;
    }

    public void init() {
        try {
            Class.forName("org.h2.Driver");
            File dbFile = new File(plugin.getDataFolder(), "auditlog");
            connection = DriverManager.getConnection(
                    "jdbc:h2:" + dbFile.getAbsolutePath() + ";AUTO_SERVER=FALSE", "", ""
            );
            createTable();
            plugin.getLogger().info("H2 database connected.");
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to connect to H2: " + e.getMessage());
        }
    }

    private void createTable() throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS audit_log (
                id          INT AUTO_INCREMENT PRIMARY KEY,
                staff_name  VARCHAR(64)  NOT NULL,
                staff_uuid  VARCHAR(36)  NOT NULL,
                target_name VARCHAR(64)  NOT NULL,
                target_uuid VARCHAR(36)  NOT NULL,
                action      VARCHAR(32)  NOT NULL,
                detail      VARCHAR(512),
                before_state VARCHAR(512),
                after_state  VARCHAR(512),
                timestamp   BIGINT       NOT NULL
            )
            """;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        }
    }

    public void insert(AuditEntry entry) {
        String sql = """
            INSERT INTO audit_log
            (staff_name, staff_uuid, target_name, target_uuid, action, detail, before_state, after_state, timestamp)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entry.getStaffName());
            ps.setString(2, entry.getStaffUUID());
            ps.setString(3, entry.getTargetName());
            ps.setString(4, entry.getTargetUUID());
            ps.setString(5, entry.getAction().name());
            ps.setString(6, entry.getDetail());
            ps.setString(7, entry.getBeforeState());
            ps.setString(8, entry.getAfterState());
            ps.setLong(9, entry.getTimestamp());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to insert audit entry: " + e.getMessage());
        }
    }

    /**
     * Query logs — all params are optional (pass null to skip that filter).
     * @param targetName  filter by target player name (partial match)
     * @param staffName   filter by staff name (partial match)
     * @param action      filter by action type string
     * @param limit       max rows to return
     */
    public List<AuditEntry> query(String targetName, String staffName, String action, int limit) {
        List<AuditEntry> results = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM audit_log WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (targetName != null) { sql.append(" AND LOWER(target_name) LIKE ?"); params.add("%" + targetName.toLowerCase() + "%"); }
        if (staffName  != null) { sql.append(" AND LOWER(staff_name)  LIKE ?"); params.add("%" + staffName.toLowerCase()  + "%"); }
        if (action     != null) { sql.append(" AND action = ?");                params.add(action.toUpperCase()); }

        sql.append(" ORDER BY timestamp DESC LIMIT ?");
        params.add(limit);

        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                results.add(new AuditEntry(
                        rs.getString("staff_name"),
                        rs.getString("staff_uuid"),
                        rs.getString("target_name"),
                        rs.getString("target_uuid"),
                        AuditEntry.ActionType.valueOf(rs.getString("action")),
                        rs.getString("detail"),
                        rs.getString("before_state"),
                        rs.getString("after_state")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Query failed: " + e.getMessage());
        }
        return results;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException ignored) {}
    }
}