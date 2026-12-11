package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

public class BOD extends Parameter {
    public BOD(double value) { super("BOD", "mg/L", value); }

    @Override public double getStandard() { return Thresholds.BOD_MAX; }
    @Override public double getIdeal() { return 0.0; }
    @Override public boolean isWithinLimit() { return value <= Thresholds.BOD_MAX; }
    @Override public String getLimitText() { return "<= " + Thresholds.BOD_MAX; }

    @Override
    public String getRemedy() {
        return "BOD is high (organic pollution): divert sewage inflow, add a sewage treatment plant or constructed wetland at the inlet.";
    }
}
