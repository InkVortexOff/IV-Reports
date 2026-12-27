package ru.inkvortex.ivreports.service;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.inkvortex.ivreports.config.Settings;
import ru.inkvortex.ivreports.model.Report;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public final class ReportService {

    private final Settings settings;
    private final ReportManager manager;

    public ReportService(Settings settings, ReportManager manager) {
        this.settings = settings;
        this.manager = manager;
    }

    private String formatDate(long millis) {
        if (millis <= 0L) {
            return "-";
        }
        return new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(millis));
    }

    public OfflinePlayer findPlayer(String name) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getName().equalsIgnoreCase(name)) {
                return online;
            }
        }
        return Bukkit.getOfflinePlayer(name);
    }

    public void submit(final Player reporter, final String targetName, final String reason) {
        if (!settings.isSelfReport() && reporter.getName().equalsIgnoreCase(targetName)) {
            settings.send(reporter, "self-report");
            return;
        }
        OfflinePlayer target = findPlayer(targetName);
        if (target == null || (target.getName() == null && !target.hasPlayedBefore())) {
            settings.send(reporter, "unknown-player", "target", targetName);
            return;
        }
        final String resolvedTarget = target.getName() == null ? targetName : target.getName();
        if (settings.isCommandLog()) {
            Bukkit.getLogger().info("[IV-Reports] " + reporter.getName() + " -> " + resolvedTarget + ": " + reason);
        }
        manager.query(new ReportManager.Query<Integer>() {
            @Override
            public Integer call() throws Exception {
                return manager.getStorage().countOpen(resolvedTarget);
            }
        }, new ReportManager.Callback<Integer>() {
            @Override
            public void done(final Integer openCount, Throwable error) {
                if (error != null || openCount == null) {
                    fail(reporter, error);
                    return;
                }
                if (settings.getMaxReportsPerTarget() > 0 && openCount >= settings.getMaxReportsPerTarget()) {
                    settings.send(reporter, "target-limit", "target", resolvedTarget);
                    return;
                }
                manager.query(new ReportManager.Query<Long>() {
                    @Override
                    public Long call() throws Exception {
                        return manager.getStorage().create(reporter.getName(), resolvedTarget, reason);
                    }
                }, new ReportManager.Callback<Long>() {
                    @Override
                    public void done(Long id, Throwable error) {
                        if (error != null || id == null) {
                            fail(reporter, error);
                            return;
                        }
                        manager.markCooldown(reporter.getUniqueId());
                        settings.send(reporter, "report-sent", "target", resolvedTarget, "id", String.valueOf(id));
                        notifyStaff(reporter, resolvedTarget, reason, id);
                    }
                });
            }
        });
    }

    private void fail(Player reporter, Throwable error) {
        reporter.sendMessage(settings.getPrefix() + "&cНе удалось сохранить жалобу. Попробуйте позже.");
        if (error != null) {
            Bukkit.getLogger().severe("[IV-Reports] Ошибка сохранения жалобы: " + error.getMessage());
        }
    }

    private void notifyStaff(Player reporter, String target, String reason, long id) {
        if (!settings.isNotifyStaffOnline()) {
            return;
        }
        for (Player staff : manager.staffOnline()) {
            if (staff.getUniqueId().equals(reporter.getUniqueId())) {
                continue;
            }
            staff.sendMessage(settings.msg("report-broadcast", "id", String.valueOf(id), "reporter",
                    reporter.getName(), "target", target, "reason", reason));
            if (settings.isSoundOnNewReport()) {
                try {
                    staff.playSound(staff.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public void sendQueueStaff(final CommandSender sender, final String status, final int page) {
        final int pageSize = settings.getMaxReportsPerPage();
        manager.query(new ReportManager.Query<Integer>() {
            @Override
            public Integer call() throws Exception {
                return manager.getStorage().count(status);
            }
        }, new ReportManager.Callback<Integer>() {
            @Override
            public void done(final Integer total, Throwable error) {
                if (error != null || total == null) {
                    sender.sendMessage(settings.getPrefix() + "&cНе удалось загрузить жалобы.");
                    return;
                }
                if (total == 0) {
                    settings.send(sender, "queue-empty");
                    return;
                }
                final int pages = Math.max(1, (total + pageSize - 1) / pageSize);
                final int safePage = Math.min(Math.max(1, page), pages);
                manager.query(new ReportManager.Query<List<Report>>() {
                    @Override
                    public List<Report> call() throws Exception {
                        return manager.getStorage().list(status, safePage, pageSize);
                    }
                }, new ReportManager.Callback<List<Report>>() {
                    @Override
                    public void done(List<Report> reports, Throwable error) {
                        if (error != null || reports == null || reports.isEmpty()) {
                            settings.send(sender, "queue-empty");
                            return;
                        }
                        sender.sendMessage(settings.msg("queue-header", "status", status,
                                "page", String.valueOf(safePage), "pages", String.valueOf(pages)));
                        for (Report report : reports) {
                            sender.sendMessage(settings.msg("queue-entry",
                                    "id", String.valueOf(report.getId()),
                                    "target", report.getTargetName() == null ? "?" : report.getTargetName(),
                                    "reporter", report.getReporterName() == null ? "?" : report.getReporterName(),
                                    "reason", report.getReason() == null ? "" : report.getReason(),
                                    "created", formatDate(report.getCreatedAt()),
                                    "status", Settings.statusWord(String.valueOf(report.getStatus()))));
                        }
                    }
                });
            }
        });
    }

    public void sendDetail(final CommandSender sender, final long id) {
        manager.query(new ReportManager.Query<Report>() {
            @Override
            public Report call() throws Exception {
                return manager.getStorage().find(id);
            }
        }, new ReportManager.Callback<Report>() {
            @Override
            public void done(Report report, Throwable error) {
                if (error != null || report == null) {
                    settings.send(sender, "report-not-found", "id", String.valueOf(id));
                    return;
                }
                sender.sendMessage(settings.getPrefix() + "&6Жалоба &e#" + report.getId());
                sender.sendMessage(settings.getPrefix() + "&7Отправитель: &f" + report.getReporterName());
                sender.sendMessage(settings.getPrefix() + "&7Нарушитель: &f" + report.getTargetName());
                sender.sendMessage(settings.getPrefix() + "&7Причина: &f" + report.getReason());
                sender.sendMessage(settings.getPrefix() + "&7Создана: &f" + formatDate(report.getCreatedAt()));
                sender.sendMessage(settings.getPrefix() + "&7Статус: &f" + Settings.statusWord(report.getStatus()));
                if (report.getReviewedBy() != null && !report.getReviewedBy().isEmpty()) {
                    sender.sendMessage(settings.getPrefix() + "&7Рассмотрел: &f" + report.getReviewedBy()
                            + " &7(" + formatDate(report.getReviewedAt()) + ")");
                }
                if (report.getComment() != null && !report.getComment().isEmpty()) {
                    sender.sendMessage(settings.getPrefix() + "&7Комментарий: &f" + report.getComment());
                }
            }
        });
    }

    public void decide(final CommandSender reviewer, final long id, final boolean approve, final String comment) {
        manager.query(new ReportManager.Query<Report>() {
            @Override
            public Report call() throws Exception {
                return manager.getStorage().find(id);
            }
        }, new ReportManager.Callback<Report>() {
            @Override
            public void done(final Report report, Throwable error) {
                if (error != null || report == null) {
                    settings.send(reviewer, "report-not-found", "id", String.valueOf(id));
                    return;
                }
                if (!report.isOpen()) {
                    settings.send(reviewer, "already-reviewed", "id", String.valueOf(id));
                    return;
                }
                final String status = approve ? "approved" : "denied";
                manager.query(new ReportManager.Query<Boolean>() {
                    @Override
                    public Boolean call() throws Exception {
                        return manager.getStorage().decide(id, status, reviewer.getName(), comment);
                    }
                }, new ReportManager.Callback<Boolean>() {
                    @Override
                    public void done(Boolean changed, Throwable error) {
                        if (error != null || changed == null || !changed) {
                            settings.send(reviewer, "already-reviewed", "id", String.valueOf(id));
                            return;
                        }
                        settings.send(reviewer, approve ? "report-approved" : "report-denied",
                                "id", String.valueOf(id));
                        Player reporter = Bukkit.getPlayerExact(report.getReporterName() == null
                                ? "" : report.getReporterName());
                        if (reporter != null) {
                            reporter.sendMessage(settings.msg("reporter-notified", "id",
                                    String.valueOf(id), "status", Settings.statusWord(status)));
                        }
                    }
                });
            }
        });
    }

    public void stats(final CommandSender sender) {
        manager.query(new ReportManager.Query<int[]>() {
            @Override
            public int[] call() throws Exception {
                return new int[]{manager.getStorage().count("open"), manager.getStorage().count("approved"),
                        manager.getStorage().count("denied"), manager.getStorage().count("all")};
            }
        }, new ReportManager.Callback<int[]>() {
            @Override
            public void done(int[] values, Throwable error) {
                if (error != null || values == null) {
                    sender.sendMessage(settings.getPrefix() + "&cНе удалось получить статистику.");
                    return;
                }
                sender.sendMessage(settings.msg("stats-header"));
                sender.sendMessage(settings.msg("stats-line", "key", "открытых", "value", String.valueOf(values[0])));
                sender.sendMessage(settings.msg("stats-line", "key", "одобрено", "value", String.valueOf(values[1])));
                sender.sendMessage(settings.msg("stats-line", "key", "отклонено", "value", String.valueOf(values[2])));
                sender.sendMessage(settings.msg("stats-line", "key", "всего", "value", String.valueOf(values[3])));
            }
        });
    }

    public void purge(final CommandSender sender, final int days) {
        final long olderThan = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L;
        manager.query(new ReportManager.Query<Integer>() {
            @Override
            public Integer call() throws Exception {
                return manager.getStorage().purge(olderThan);
            }
        }, new ReportManager.Callback<Integer>() {
            @Override
            public void done(Integer removed, Throwable error) {
                if (error != null || removed == null) {
                    sender.sendMessage(settings.getPrefix() + "&cНе удалось очистить жалобы.");
                    return;
                }
                sender.sendMessage(settings.getPrefix() + "&aУдалено жалоб: &e" + removed);
            }
        });
    }
}
