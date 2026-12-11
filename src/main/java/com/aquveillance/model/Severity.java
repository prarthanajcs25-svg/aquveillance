package com.aquveillance.model;

public enum Severity {
    LOW("Low", 3, 14, "#2e8b57"),
    MEDIUM("Medium", 2, 7, "#ef6c00"),
    HIGH("High", 1, 3, "#c62828");

    private final String label;
    private final int priority;       // 1 = most urgent
    private final int cleanupDays;    // default days allowed to complete a cleanup
    private final String colorHex;

    Severity(String label, int priority, int cleanupDays, String colorHex) {
        this.label = label;
        this.priority = priority;
        this.cleanupDays = cleanupDays;
        this.colorHex = colorHex;
    }
    public String getLabel() { return label; }
    public int getPriority() { return priority; }
    public int getCleanupDays() { return cleanupDays; }
    public String getColorHex() { return colorHex; }
    @Override public String toString() { return label; }
}
