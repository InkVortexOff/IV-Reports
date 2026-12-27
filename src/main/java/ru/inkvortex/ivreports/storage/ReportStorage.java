package ru.inkvortex.ivreports.storage;

import ru.inkvortex.ivreports.model.Report;

import java.util.List;

public interface ReportStorage {

    void init() throws Exception;

    long create(String reporter, String target, String reason) throws Exception;

    Report find(long id) throws Exception;

    int countOpen(String target) throws Exception;

    List<Report> list(String status, int page, int pageSize) throws Exception;

    List<Report> listByReporter(String reporter, int limit) throws Exception;

    int count(String status) throws Exception;

    boolean decide(long id, String status, String reviewer, String comment) throws Exception;

    int purge(long olderThanMillis) throws Exception;

    void close();
}
