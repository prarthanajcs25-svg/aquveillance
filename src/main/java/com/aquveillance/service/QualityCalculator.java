package com.aquveillance.service;

import com.aquveillance.model.Parameter;
import com.aquveillance.model.QualityGrade;

import java.util.List;

/** Strategy interface for turning measured parameters into a single quality index. */
public interface QualityCalculator {
    double calculateWqi(List<Parameter> parameters);

    default QualityGrade gradeFor(double wqi) { return QualityGrade.fromWqi(wqi); }

    static QualityCalculator standard() { return new WqiCalculator(); }

    static String describeScale() {
        return "WQI 0-25 Excellent | 26-50 Good | 51-75 Poor | 76-100 Very Poor | above 100 Critical";
    }
}
