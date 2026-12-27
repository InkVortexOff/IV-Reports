package ru.inkvortex.ivreports.config;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import ru.inkvortex.ivreports.util.Text;

import java.util.ArrayList;
import java.util.List;

public final class Settings {

    private FileConfiguration config;

    public void load(FileConfiguration config) {
        this.config = config;
    }

    public String getStorage() {
        return config.getString("settings.storage", "sqlite");
    }

    public String getDatabaseFile() {
        return config.getString("database.file", "reports.db");
    }

    public int getCooldownSeconds() {
        return config.getInt("settings.cooldown-seconds", 60);
    }

    public int getMaxReasonLength() {
        return config.getInt("settings.max-reason-length", 200);
    }

    public int getMinReasonLength() {
        return config.getInt("settings.min-reason-length", 4);
    }

    public boolean isSelfReport() {
        return config.getBoolean("settings.self-report", false);
    }

    public int getMaxReportsPerTarget() {
        return config.getInt("settings.max-reports-per-target", 3);
    }

    public int getAutoExpireDays() {
        return config.getInt("settings.auto-expire-days", 14);
    }

    public boolean isNotifyStaffOnline() {
        return config.getBoolean("settings.notify-staff-online", true);
    }

    public boolean isSoundOnNewReport() {
        return config.getBoolean("settings.sound-on-new-report", true);
    }

    public boolean isCommandLog() {
        return config.getBoolean("settings.command-log", true);
    }

    public int getMaxReportsPerPage() {
        return Math.max(1, config.getInt("settings.max-reports-per-page", 8));
    }

    public String getPrefix() {
        return Text.color(config.getString("messages.prefix", ""));
    }

    public String msg(String key, String... pairs) {
        return getPrefix() + Text.apply(config.getString("messages." + key, ""), pairs);
    }

    public List<String> lines(String key) {
        List<String> result = new ArrayList<String>();
        for (String line : config.getStringList("messages." + key)) {
            result.add(getPrefix() + Text.color(line));
        }
        return result;
    }

    public void send(CommandSender sender, String key, String... pairs) {
        sender.sendMessage(msg(key, pairs));
    }

    public static String statusWord(String status) {
        if ("approved".equalsIgnoreCase(status)) {
            return "одобрена";
        }
        if ("denied".equalsIgnoreCase(status)) {
            return "отклонена";
        }
        return "открыта";
    }
}
