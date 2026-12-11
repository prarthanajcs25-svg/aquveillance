package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

public class PHParameter extends Parameter {
    public PHParameter(double value) { super("pH", "", value); }

    @Override public double getStandard() { return Thresholds.PH_MAX; }
    @Override public double getIdeal() { return Thresholds.PH_IDEAL; }
    @Override public boolean isWithinLimit() { return value >= Thresholds.PH_MIN && value <= Thresholds.PH_MAX; }
    @Override public String getLimitText() { return Thresholds.PH_MIN + " - " + Thresholds.PH_MAX; }

    /** pH can be wrong on both sides of neutral, so the deviation is measured as an absolute value. */
    @Override
    public double getSubIndex() {
        double qi = Math.abs(value - getIdeal()) / (getStandard() - getIdeal()) * 100.0;
        return Math.min(qi, Thresholds.MAX_SUB_INDEX);
    }

    @Override public String getProblem() { return value > Thresholds.PH_MAX ? "High pH (alkaline)" : "Low pH (acidic)"; }

    @Override
    public String getRemedy() {
        return value > Thresholds.PH_MAX
                ? "pH is high (alkaline): check for algal bloom or industrial/detergent inflow and treat the source."
                : "pH is low (acidic): trace acidic industrial discharge and neutralise it at the source.";
    }
}
