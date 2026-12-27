package ru.inkvortex.ivreports.storage;

import ru.inkvortex.ivreports.model.Report;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class SqliteReportStorage implements ReportStorage {

    private final String jdbcUrl;
    private Connection connection;

    public SqliteReportStorage(String filePath) {
        this.jdbcUrl = "jdbc:sqlite:" + filePath;
    }

    @Override
    public synchronized void init() throws Exception {
        connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode=WAL");
            statement.execute("PRAGMA busy_timeout=5000");
            statement.execute("PRAGMA foreign_keys=ON");
            statement.execute("CREATE TABLE IF NOT EXISTS reports ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "reporter TEXT NOT NULL,"
                    + "target TEXT NOT NULL,"
                    + "reason TEXT NOT NULL,"
                    + "created_at INTEGER NOT NULL,"
                    + "status TEXT NOT NULL DEFAULT 'open',"
                    + "reviewed_by TEXT,"
                    + "reviewed_at INTEGER NOT NULL DEFAULT 0,"
                    + "comment TEXT)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_reports_status ON reports(status)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_reports_target ON reports(target)");
        }
    }

    @Override
    public synchronized long create(String reporter, String target, String reason) throws Exception {
        String sql = "INSERT INTO reports (reporter, target, reason, created_at, status) VALUES (?, ?, ?, ?, 'open')";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, reporter);
            statement.setString(2, target);
            statement.setString(3, reason);
            statement.setLong(4, System.currentTimeMillis());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Не удалось получить ID жалобы");
    }

    @Override
    public synchronized Report find(long id) throws Exception {
        String sql = "SELECT id, reporter, target, reason, created_at, status, reviewed_by, reviewed_at, comment "
                + "FROM reports WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public synchronized int countOpen(String target) throws Exception {
        String sql = "SELECT COUNT(*) FROM reports WHERE target = ? COLLATE NOCASE AND status = 'open'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, target);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public synchronized List<Report> list(String status, int page, int pageSize) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT id, reporter, target, reason, created_at, status, "
                + "reviewed_by, reviewed_at, comment FROM reports");
        boolean filter = status != null && !"all".equalsIgnoreCase(status);
        if (filter) {
            sql.append(" WHERE status = ?");
        }
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?");
        List<Report> result = new ArrayList<Report>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            if (filter) {
                statement.setString(index++, status);
            }
            statement.setInt(index++, pageSize);
            statement.setInt(index, Math.max(0, page - 1) * pageSize);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    @Override
    public synchronized List<Report> listByReporter(String reporter, int limit) throws Exception {
        String sql = "SELECT id, reporter, target, reason, created_at, status, reviewed_by, reviewed_at, comment "
                + "FROM reports WHERE reporter = ? COLLATE NOCASE ORDER BY created_at DESC LIMIT ?";
        List<Report> result = new ArrayList<Report>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reporter);
            statement.setInt(2, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    @Override
    public synchronized int count(String status) throws Exception {
        boolean filter = status != null && !"all".equalsIgnoreCase(status);
        String sql = filter ? "SELECT COUNT(*) FROM reports WHERE status = ?" : "SELECT COUNT(*) FROM reports";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filter) {
                statement.setString(1, status);
            }
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public synchronized boolean decide(long id, String status, String reviewer, String comment) throws Exception {
        String sql = "UPDATE reports SET status = ?, reviewed_by = ?, reviewed_at = ?, comment = ? "
                + "WHERE id = ? AND status = 'open'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setString(2, reviewer);
            statement.setLong(3, System.currentTimeMillis());
            statement.setString(4, comment);
            statement.setLong(5, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public synchronized int purge(long olderThanMillis) throws Exception {
        String sql = "DELETE FROM reports WHERE created_at < ? AND status != 'open'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, olderThanMillis);
            return statement.executeUpdate();
        }
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private Report map(ResultSet rs) throws SQLException {
        String comment = rs.getString("comment");
        String reviewedBy = rs.getString("reviewed_by");
        return new Report(
                rs.getLong("id"),
                rs.getString("reporter"),
                rs.getString("target"),
                rs.getString("reason"),
                rs.getLong("created_at"),
                rs.getString("status"),
                reviewedBy,
                rs.getLong("reviewed_at"),
                comment == null ? "" : comment
        );
    }
}
