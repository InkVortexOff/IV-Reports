package ru.inkvortex.ivreports;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import ru.inkvortex.ivreports.command.ReportsCommand;
import ru.inkvortex.ivreports.config.Settings;
import ru.inkvortex.ivreports.service.ReportManager;
import ru.inkvortex.ivreports.service.ReportService;
import ru.inkvortex.ivreports.storage.ReportStorage;
import ru.inkvortex.ivreports.storage.SqliteReportStorage;

import java.io.File;

public final class IVReportsPlugin extends JavaPlugin {

    private Settings settings;
    private ReportManager manager;
    private ReportService service;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = new Settings();
        settings.load(getConfig());

        File storageFile = new File(getDataFolder(), settings.getDatabaseFile());
        File parent = storageFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            getLogger().severe("Не удалось создать папку данных: " + parent.getAbsolutePath());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        ReportStorage storage = new SqliteReportStorage(storageFile.getAbsolutePath());
        try {
            storage.init();
        } catch (Exception exception) {
            getLogger().severe("Не удалось открыть базу данных: " + exception.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        manager = new ReportManager(this, storage);
        service = new ReportService(settings, manager);

        ReportsCommand executor = new ReportsCommand(this);
        for (String name : new String[]{"report", "reports", "reportadmin"}) {
            PluginCommand command = getCommand(name);
            if (command == null) {
                getLogger().warning("Команда /" + name + " не зарегистрирована в plugin.yml");
                continue;
            }
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        getLogger().info("IV-Reports enabled. Storage: SQLite (" + storageFile.getName() + ")");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.shutdown();
            manager.getStorage().close();
        }
        getLogger().info("IV-Reports disabled.");
    }

    public Settings getSettings() {
        return settings;
    }

    public ReportManager getManager() {
        return manager;
    }

    public ReportService getService() {
        return service;
    }
}
