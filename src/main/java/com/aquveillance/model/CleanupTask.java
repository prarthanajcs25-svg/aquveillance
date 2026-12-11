package com.aquveillance.model;

import java.time.LocalDate;

public class CleanupTask {
    private int id;
    private final int incidentId;
    private Integer volunteerId;        // null until a volunteer is assigned
    private final String description;
    private TaskStatus status;
    private final LocalDate assignedOn;
    private LocalDate dueDate;
    private Severity priority = Severity.MEDIUM;
    private String notes;

    // joined, display only
    private String lakeName;
    private String incidentType;
    private String volunteerName;

    public CleanupTask(int incidentId, String description, LocalDate dueDate) {
        this(0, incidentId, null, description, TaskStatus.PENDING, LocalDate.now(), dueDate);
    }
    public CleanupTask(int id, int incidentId, Integer volunteerId, String description, TaskStatus status,
                       LocalDate assignedOn, LocalDate dueDate) {
        this.id = id; this.incidentId = incidentId; this.volunteerId = volunteerId; this.description = description;
        this.status = status; this.assignedOn = assignedOn; this.dueDate = dueDate;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getIncidentId() { return incidentId; }
    public Integer getVolunteerId() { return volunteerId; }
    public void setVolunteerId(Integer volunteerId) { this.volunteerId = volunteerId; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public LocalDate getAssignedOn() { return assignedOn; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public Severity getPriority() { return priority; }
    public void setPriority(Severity priority) { this.priority = priority; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getLakeName() { return lakeName; }
    public String getIncidentType() { return incidentType; }
    public String getVolunteerName() { return volunteerName; }
    public void setContext(String lakeName, String incidentType, String volunteerName) {
        this.lakeName = lakeName; this.incidentType = incidentType; this.volunteerName = volunteerName;
    }
}
