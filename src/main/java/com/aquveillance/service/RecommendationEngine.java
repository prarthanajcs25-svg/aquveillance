package com.aquveillance.service;

import com.aquveillance.model.Parameter;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.model.Recommendation;
import com.aquveillance.model.Severity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Suggests restoration measures based on which parameters fail, worst parameter first. */
public class RecommendationEngine {

    public List<String> recommend(Reading reading) {
        List<Parameter> failing = new ArrayList<>();
        for (Parameter p : reading.toParameters()) {
            if (!p.isWithinLimit()) failing.add(p);
        }
        failing.sort(Comparator.comparingDouble(Parameter::getSubIndex).reversed());

        List<String> advice = new ArrayList<>();
        for (Parameter p : failing) advice.add(p.getRemedy());
        if (reading.getGrade() == QualityGrade.CRITICAL) {
            advice.add("Lake is in the Critical band: report an incident and assign a cleanup team immediately.");
        }
        if (advice.isEmpty()) {
            advice.add(noLimitExceeded(reading));
        }
        return advice;
    }

    /** Structured recommendations (one per failing parameter) for the Restoration screen. */
    public List<Recommendation> detailed(String lakeName, Reading reading) {
        List<Recommendation> list = new ArrayList<>();
        boolean critical = reading.getGrade() == QualityGrade.CRITICAL;
        for (Parameter p : reading.toParameters()) {
            if (p.isWithinLimit()) continue;
            Severity priority = (critical || p.getSubIndex() >= 150) ? Severity.HIGH : Severity.MEDIUM;
            list.add(new Recommendation(lakeName, p.getProblem(), p.getName(), p.getRemedy(), priority,
                    reading.getRecordedAt()));
        }
        list.sort(Comparator.comparingInt((Recommendation r) -> r.getPriority().getPriority())
                .thenComparing(Recommendation::getLakeName));
        return list;
    }

    /** No parameter breaks its limit: say so honestly, but flag a poor combined index and the closest parameter. */
    private String noLimitExceeded(Reading reading) {
        QualityGrade grade = reading.getGrade();
        if (grade == null || grade.ordinal() <= QualityGrade.GOOD.ordinal()) {
            return "All parameters are within limits. Continue routine monitoring.";
        }
        Parameter closest = null;
        for (Parameter p : reading.toParameters()) {
            if (closest == null || p.getSubIndex() > closest.getSubIndex()) closest = p;
        }
        return String.format("No single parameter exceeds its limit, but the combined index is %s. "
                + "Increase sampling frequency and watch %s, which is at %.0f%% of its limit.",
                grade, closest.getName(), closest.getSubIndex());
    }
}
