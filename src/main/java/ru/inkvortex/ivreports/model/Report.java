package ru.inkvortex.ivreports.model;

public final class Report {

    private final long id;
    private final String reporterName;
    private final String targetName;
    private final String reason;
    private final long createdAt;
    private final String status;
    private final String reviewedBy;
    private final long reviewedAt;
    private final String comment;

    public Report(long id, String reporterName, String targetName, String reason, long createdAt,
                  String status, String reviewedBy, long reviewedAt, String comment) {
        this.id = id;
        this.reporterName = reporterName;
        this.targetName = targetName;
        this.reason = reason;
        this.createdAt = createdAt;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
        this.comment = comment;
    }

    public long getId() {
        return id;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getTargetName() {
        return targetName;
    }

    public String getReason() {
        return reason;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public String getStatus() {
        return status;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public long getReviewedAt() {
        return reviewedAt;
    }

    public String getComment() {
        return comment;
    }

    public boolean isOpen() {
        return "open".equals(status);
    }
}
