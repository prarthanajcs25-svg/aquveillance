package com.aquveillance.model;

/** Water quality grade derived from the Water Quality Index (lower WQI = cleaner water). */
public enum QualityGrade {
    EXCELLENT("Excellent", 25, "#2e7d32"),
    GOOD("Good", 50, "#7cb342"),
    POOR("Poor", 75, "#f9a825"),
    VERY_POOR("Very Poor", 100, "#ef6c00"),
    CRITICAL("Critical", Double.MAX_VALUE, "#c62828");

    private final String label;
    private final double upperLimit;
    private final String colorHex;

    QualityGrade(String label, double upperLimit, String colorHex) {
        this.label = label;
        this.upperLimit = upperLimit;
        this.colorHex = colorHex;
    }

    public String getLabel() { return label; }
    public double getUpperLimit() { return upperLimit; }
    public String getColorHex() { return colorHex; }

    public static QualityGrade fromWqi(double wqi) {
        for (QualityGrade g : values()) {
            if (wqi <= g.upperLimit) return g;
        }
        return CRITICAL;
    }

    @Override
    public String toString() { return label; }
}
