package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

public class DissolvedOxygen extends Parameter {
    public DissolvedOxygen(double value) { super("Dissolved Oxygen", "mg/L", value); }

    @Override public double getStandard() { return Thresholds.DO_MIN; }
    @Override public double getIdeal() { return Thresholds.DO_IDEAL; }
    @Override public boolean isWithinLimit() { return value >= Thresholds.DO_MIN; }
    @Override public String getLimitText() { return ">= " + Thresholds.DO_MIN; }

    @Override public String getProblem() { return "Low dissolved oxygen"; }

    @Override
    public String getRemedy() {
        return "Dissolved oxygen is low: install aerators / fountains and reduce organic load entering the lake.";
    }
}
