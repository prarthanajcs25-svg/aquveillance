package com.aquveillance.model;

import java.time.LocalDate;

public class Incident {
    private int id;
    private int lakeId;
    private IncidentType type;
    private Severity severity;
    private String description;
    private LocalDate reportedOn;
    private boolean resolved;
    private String lakeName;   // joined
    private Integer reportedBy;  // user id, null for system-raised incidents
    private String reporterName; // joined

    public Incident(int lakeId, IncidentType type, Severity severity, String description) {
        this(0, lakeId, type, severity, description, LocalDate.now(), false, null);
    }
    public Incident(int id, int lakeId, IncidentType type, Severity severity, String description,
                    LocalDate reportedOn, boolean resolved, String lakeName) {
        this.id = id; this.lakeId = lakeId; this.type = type; this.severity = severity;
        this.description = description; this.reportedOn = reportedOn; this.resolved = resolved; this.lakeName = lakeName;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getLakeId() { return lakeId; }
    public IncidentType getType() { return type; }
    public Severity getSeverity() { return severity; }
    public String getDescription() { return description; }
    public LocalDate getReportedOn() { return reportedOn; }
    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
    public String getLakeName() { return lakeName; }
    public Integer getReportedBy() { return reportedBy; }
    public String getReporterName() { return reporterName == null ? "System" : reporterName; }
    public void setReporter(Integer userId, String name) { this.reportedBy = userId; this.reporterName = name; }
    @Override public String toString() { return lakeName + " - " + type; }
}
