package com.aquveillance.util;

/**
 * Central place for every limit used by the Water Quality Index.
 * NOTE: these are indicative limits (based on commonly used BIS / CPCB water-quality criteria).
 * Cross-check them with your faculty guide and change them here if a different standard is required.
 */
public final class Thresholds {
    private Thresholds() { }

    // Permissible limits (Si) and ideal values (V0) used by the weighted-arithmetic WQI
    public static final double PH_MIN = 6.5;
    public static final double PH_MAX = 8.5;
    public static final double PH_IDEAL = 7.0;

    public static final double DO_MIN = 5.0;          // mg/L, must be at least this
    public static final double DO_IDEAL = 8.3;        // mg/L, approx. saturation at 25 C

    public static final double BOD_MAX = 3.0;         // mg/L
    public static final double TURBIDITY_MAX = 10.0;  // NTU
    public static final double TDS_MAX = 500.0;       // mg/L

    /** A single parameter can never contribute more than this to the index. */
    public static final double MAX_SUB_INDEX = 200.0;

    // Valid input ranges (anything outside is a sensor/typing error)
    public static final double PH_RANGE_MIN = 0.0;
    public static final double PH_RANGE_MAX = 14.0;
    public static final double DO_RANGE_MAX = 20.0;
    public static final double BOD_RANGE_MAX = 200.0;
    public static final double TURBIDITY_RANGE_MAX = 1000.0;
    public static final double TDS_RANGE_MAX = 10000.0;
}
