package com.aquveillance.service;

import com.aquveillance.model.Reading;
import com.aquveillance.util.Thresholds;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * Produces realistic-looking (but simulated) readings. A pollution factor between 0 (clean) and 1 (heavily
 * polluted) is mapped onto the sub-index scale used by the WQI, with a little random noise per parameter.
 */
public final class ReadingGenerator {
    private ReadingGenerator() { }

    public static double factorFromWqi(double wqi) {
        return Math.min(1.0, Math.max(0.01, (wqi - 12.0) / 190.0));
    }

    public static Reading generate(int stationId, double factor, Random rnd, LocalDateTime when) {
        double qi = 12.0 + 190.0 * factor;
        double ph = scale(Thresholds.PH_IDEAL, Thresholds.PH_MAX, noisy(qi, rnd), 0.5);
        double dO = scale(Thresholds.DO_IDEAL, Thresholds.DO_MIN, noisy(qi, rnd), 1.0);
        double bod = scale(0, Thresholds.BOD_MAX, noisy(qi, rnd), 6.0);
        double turb = scale(0, Thresholds.TURBIDITY_MAX, noisy(qi, rnd), 3.0);
        double tds = Math.max(120, scale(0, Thresholds.TDS_MAX, noisy(qi, rnd), 1.5));
        return new Reading(stationId, when, round(ph, 2), round(Math.max(0.2, dO), 2), round(bod, 2),
                round(turb, 1), round(tds, 0));
    }

    private static double noisy(double qi, Random rnd) {
        return Math.max(1.0, qi * (1.0 + rnd.nextGaussian() * 0.10));
    }

    /** Converts a sub-index back into a measured value; beyond the limit the value grows faster (factor k). */
    private static double scale(double ideal, double standard, double qi, double k) {
        double q = qi <= 100 ? qi / 100.0 : 1.0 + (qi - 100.0) / 100.0 * k;
        return ideal + (standard - ideal) * q;
    }

    private static double round(double v, int places) {
        double m = Math.pow(10, places);
        return Math.round(v * m) / m;
    }
}
