package com.aquveillance.model;

import com.aquveillance.util.Thresholds;

/**
 * One measured water-quality parameter. Sub-classes supply the permissible limit (Si), the ideal
 * value (V0), a pass/fail check and a remedy. The quality rating is
 *   qi = (Vi - V0) / (Si - V0) * 100   (0 = ideal, 100 = exactly at the limit, capped at 200)
 * and the weight is wi = 1 / Si (the classical weighted-arithmetic WQI).
 */
public abstract class Parameter {
    private final String name;
    private final String unit;
    protected final double value;

    protected Parameter(String name, String unit, double value) {
        this.name = name;
        this.unit = unit;
        this.value = value;
    }

    public abstract double getStandard();
    public abstract double getIdeal();
    public abstract boolean isWithinLimit();
    public abstract String getLimitText();
    public abstract String getRemedy();

    /** Short description of what is wrong when the parameter is outside its limit. */
    public String getProblem() { return "Elevated " + name; }

    public double getSubIndex() {
        double qi = (value - getIdeal()) / (getStandard() - getIdeal()) * 100.0;
        return Math.min(Math.max(qi, 0.0), Thresholds.MAX_SUB_INDEX);
    }

    public double getWeight() { return 1.0 / getStandard(); }

    public String getName() { return name; }
    public String getUnit() { return unit; }
    public double getValue() { return value; }

    public String getAlertMessage() {
        String unitText = unit.isEmpty() ? "" : " " + unit;
        return String.format("%s = %.2f%s (limit %s)", name, value, unitText, getLimitText());
    }

    @Override
    public String toString() { return name + "=" + value; }
}
