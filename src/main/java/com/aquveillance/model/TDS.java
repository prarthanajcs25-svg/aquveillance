package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

public class TDS extends Parameter {
    public TDS(double value) { super("TDS", "mg/L", value); }

    @Override public double getStandard() { return Thresholds.TDS_MAX; }
    @Override public double getIdeal() { return 0.0; }
    @Override public boolean isWithinLimit() { return value <= Thresholds.TDS_MAX; }
    @Override public String getLimitText() { return "<= " + Thresholds.TDS_MAX; }

    @Override
    public String getRemedy() {
        return "TDS is high: inspect dissolved-salt sources such as effluent or greywater inflow and restrict them at source.";
    }
}
