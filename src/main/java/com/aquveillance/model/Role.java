package com.aquveillance.model;

import java.util.EnumSet;
import java.util.Set;

import static com.aquveillance.model.Permission.*;

/** Role-based access control: each role owns a fixed set of permissions. */
public enum Role {
    ADMIN("Administrator", "#7b3fb8", "Full access, including users, volunteers and the activity log.",
            EnumSet.allOf(Permission.class)),
    INSPECTOR("Inspector", "#0b78b5", "Records readings, manages stations, incidents and cleanup tasks.",
            EnumSet.of(VIEW_DASHBOARD, VIEW_ANALYTICS, VIEW_LAKES, MANAGE_STATIONS, ADD_READING, REPORT_INCIDENT,
                    MANAGE_INCIDENTS, VIEW_TASKS, MANAGE_TASKS, VIEW_RESTORATION, EXPORT_REPORTS)),
    VOLUNTEER("Volunteer", "#2e8b57", "Sees assigned cleanup tasks and updates their progress.",
            EnumSet.of(VIEW_DASHBOARD, VIEW_LAKES, REPORT_INCIDENT, VIEW_OWN_TASKS, UPDATE_OWN_TASKS)),
    CITIZEN("Citizen", "#c77700", "Views lake health and reports pollution incidents.",
            EnumSet.of(VIEW_DASHBOARD, VIEW_LAKES, REPORT_INCIDENT));

    private final String label;
    private final String colorHex;
    private final String description;
    private final Set<Permission> permissions;

    Role(String label, String colorHex, String description, Set<Permission> permissions) {
        this.label = label;
        this.colorHex = colorHex;
        this.description = description;
        this.permissions = permissions;
    }

    public boolean can(Permission p) { return permissions.contains(p); }
    public String getLabel() { return label; }
    public String getColorHex() { return colorHex; }
    public String getDescription() { return description; }

    @Override public String toString() { return label; }
}
