package ru.inkvortex.ivreports.service;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.inkvortex.ivreports.model.Report;
import ru.inkvortex.ivreports.storage.ReportStorage;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class ReportManager {

    public interface Callback<T> {
        void done(T value, Throwable error);
    }

    private final Plugin plugin;
    private final ReportStorage storage;
    private final ExecutorService executor;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<UUID, Long>();

    public ReportManager(Plugin plugin, ReportStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.executor = Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "IV-Reports-DB");
                thread.setDaemon(true);
                return thread;
            }
        });
    }

    public void runAsync(final Runnable task) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    task.run();
                } catch (Throwable error) {
                    plugin.getLogger().severe("Ошибка БД: " + error.getMessage());
                }
            }
        });
    }

    public <T> void query(final Query<T> query, final Callback<T> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                T value = null;
                Throwable error = null;
                try {
                    value = query.call();
                } catch (Throwable throwable) {
                    error = throwable;
                }
                final T finalValue = value;
                final Throwable finalError = error;
                plugin.getServer().getScheduler().runTask(plugin, new Runnable() {
                    @Override
                    public void run() {
                        callback.done(finalValue, finalError);
                    }
                });
            }
        });
    }

    public interface Query<T> {
        T call() throws Exception;
    }

    public ExecutorService executor() {
        return executor;
    }

    public boolean isOnCooldown(UUID uuid, int cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            return false;
        }
        Long last = cooldowns.get(uuid);
        return last != null && System.currentTimeMillis() - last < cooldownSeconds * 1000L;
    }

    public long cooldownLeft(UUID uuid, int cooldownSeconds) {
        Long last = cooldowns.get(uuid);
        if (last == null) {
            return 0L;
        }
        long left = cooldownSeconds * 1000L - (System.currentTimeMillis() - last);
        return left <= 0 ? 0L : (left + 999L) / 1000L;
    }

    public void markCooldown(UUID uuid) {
        cooldowns.put(uuid, System.currentTimeMillis());
    }

    public void clearCooldown(UUID uuid) {
        cooldowns.remove(uuid);
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    public ReportStorage getStorage() {
        return storage;
    }

    public List<Player> staffOnline() {
        List<Player> staff = new java.util.ArrayList<Player>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("ivreports.staff")) {
                staff.add(player);
            }
        }
        return staff;
    }
}
