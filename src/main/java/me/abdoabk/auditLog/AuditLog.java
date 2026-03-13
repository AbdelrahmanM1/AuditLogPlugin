package me.abdoabk.auditLog;

import me.abdoabk.auditLog.command.AuditLogCommand;
import me.abdoabk.auditLog.listener.StaffActionListener;
import me.abdoabk.auditLog.storage.H2Manager;
import org.bukkit.plugin.java.JavaPlugin;

public final class AuditLog extends JavaPlugin {

    private static AuditLog instance;
    private H2Manager h2Manager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        h2Manager = new H2Manager(this);
        h2Manager.init();

        registerCommands();
        registerListener();

        getLogger().info("AuditLog Enabled - Made by 3bdoabk");
    }

    @Override
    public void onDisable() {
        if (h2Manager != null) h2Manager.close();
        getLogger().info("AuditLog Disabled - Made by 3bdoabk");
    }

    public void registerCommands() {
        getCommand("auditlog").setExecutor(new AuditLogCommand(this));
    }

    public void registerListener() {
        getServer().getPluginManager().registerEvents(new StaffActionListener(this), this);
    }

    public static AuditLog getInstance() { return instance; }
    public H2Manager getH2Manager() { return h2Manager; }
}