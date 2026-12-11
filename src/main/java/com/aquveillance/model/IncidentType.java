package com.aquveillance.model;

public enum IncidentType {
    SEWAGE_INFLOW("Sewage Inflow"),
    GARBAGE_DUMPING("Garbage Dumping"),
    ENCROACHMENT("Encroachment"),
    INDUSTRIAL_EFFLUENT("Industrial Effluent"),
    ALGAL_BLOOM("Algal Bloom"),
    FISH_KILL("Fish Kill"),
    POOR_WATER_QUALITY("Poor Water Quality");

    private final String label;
    IncidentType(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
