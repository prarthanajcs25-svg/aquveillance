package com.aquveillance.model;

public enum TaskStatus {
    PENDING("Pending", "#78909c"),
    ASSIGNED("Assigned", "#0b78b5"),
    IN_PROGRESS("In progress", "#ef6c00"),
    COMPLETED("Completed", "#2e8b57");

    private final String label;
    private final String colorHex;

    TaskStatus(String label, String colorHex) { this.label = label; this.colorHex = colorHex; }
    public String getLabel() { return label; }
    public String getColorHex() { return colorHex; }
    @Override public String toString() { return label; }
}
