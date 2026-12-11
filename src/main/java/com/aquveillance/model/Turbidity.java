package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

public class Turbidity extends Parameter {
    public Turbidity(double value) { super("Turbidity", "NTU", value); }

    @Override public double getStandard() { return Thresholds.TURBIDITY_MAX; }
    @Override public double getIdeal() { return 0.0; }
    @Override public boolean isWithinLimit() { return value <= Thresholds.TURBIDITY_MAX; }
    @Override public String getLimitText() { return "<= " + Thresholds.TURBIDITY_MAX; }

    @Override
    public String getRemedy() {
        return "Turbidity is high: install silt traps at inlets, plan desilting and stop construction-debris dumping.";
    }
}
