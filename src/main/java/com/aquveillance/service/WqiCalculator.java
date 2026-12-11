package com.aquveillance.service;

import com.aquveillance.model.Parameter;

import java.util.List;

/** Weighted-arithmetic Water Quality Index:  WQI = sum(wi * qi) / sum(wi). */
public class WqiCalculator implements QualityCalculator {

    @Override
    public double calculateWqi(List<Parameter> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            throw new IllegalArgumentException("At least one parameter is required to calculate the WQI");
        }
        double weightedSum = 0;
        double weightTotal = 0;
        for (Parameter p : parameters) {          // runtime polymorphism: each subclass supplies its own limits
            weightedSum += p.getWeight() * p.getSubIndex();
            weightTotal += p.getWeight();
        }
        return Math.round(weightedSum / weightTotal * 10.0) / 10.0;
    }
}
