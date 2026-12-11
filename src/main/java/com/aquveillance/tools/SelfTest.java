package com.aquveillance.tools;

import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.exceptions.InvalidReadingException;
import com.aquveillance.model.BOD;
import com.aquveillance.model.DissolvedOxygen;
import com.aquveillance.model.Lake;
import com.aquveillance.model.PHParameter;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Role;
import com.aquveillance.model.User;
import com.aquveillance.model.Pond;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.model.WaterBody;
import com.aquveillance.service.PasswordHasher;
import com.aquveillance.service.QualityCalculator;
import com.aquveillance.service.ReadingGenerator;
import com.aquveillance.service.ReadingService;
import com.aquveillance.service.RecommendationEngine;
import com.aquveillance.service.SensorSimulator;
import com.aquveillance.service.Session;
import com.aquveillance.util.TextUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Self-contained test runner (no database, no JUnit needed).
 * Run:  java com.aquveillance.tools.SelfTest   -> prints PASS/FAIL per check and exits with code 1 on any failure.
 */
public class SelfTest {
    private static int passed = 0;
    private static int failed = 0;

    @FunctionalInterface
    private interface Throwing { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        QualityCalculator calc = QualityCalculator.standard();

        // ---- WQI maths ----
        Reading ideal = new Reading(1, 7.0, 8.3, 0, 0, 0);
        check("T01 ideal water has WQI 0 and grade Excellent",
                calc.calculateWqi(ideal.toParameters()) == 0.0 && calc.gradeFor(0.0) == QualityGrade.EXCELLENT);

        Reading atLimit = new Reading(1, 8.5, 5.0, 3.0, 10.0, 500.0);
        double limitWqi = calc.calculateWqi(atLimit.toParameters());
        check("T02 every parameter exactly at its limit gives WQI 100 (Very Poor)",
                limitWqi == 100.0 && calc.gradeFor(limitWqi) == QualityGrade.VERY_POOR);

        Reading polluted = new Reading(1, 9.1, 0.8, 30, 45, 1100);
        double pollutedWqi = calc.calculateWqi(polluted.toParameters());
        check("T03 heavily polluted reading is Critical with 5 alerts",
                calc.gradeFor(pollutedWqi) == QualityGrade.CRITICAL && polluted.getAlerts().size() == 5);

        check("T04 pH is penalised on the acidic side too (pH 5.5 -> sub-index 100)",
                Math.abs(new PHParameter(5.5).getSubIndex() - 100.0) < 1e-9);
        check("T05 dissolved oxygen above saturation never gives a negative sub-index",
                new DissolvedOxygen(12.0).getSubIndex() == 0.0);
        check("T06 a single parameter is capped at 200", new BOD(100).getSubIndex() == 200.0);
        check("T07 pH 6.5 and 8.5 are inside the limit, 8.6 is outside",
                new PHParameter(6.5).isWithinLimit() && new PHParameter(8.5).isWithinLimit()
                        && !new PHParameter(8.6).isWithinLimit());

        // ---- grade boundaries ----
        check("T08 grade boundaries (25, 25.1, 50, 75, 100, 100.1)",
                QualityGrade.fromWqi(25) == QualityGrade.EXCELLENT && QualityGrade.fromWqi(25.1) == QualityGrade.GOOD
                        && QualityGrade.fromWqi(50) == QualityGrade.GOOD && QualityGrade.fromWqi(75) == QualityGrade.POOR
                        && QualityGrade.fromWqi(100) == QualityGrade.VERY_POOR
                        && QualityGrade.fromWqi(100.1) == QualityGrade.CRITICAL);

        // ---- validation and parsing (custom exceptions) ----
        expectInvalid("T09 pH 15 is rejected", () -> new Reading(1, 15, 5, 1, 1, 100).validate());
        expectInvalid("T10 negative BOD is rejected", () -> new Reading(1, 7, 5, -1, 1, 100).validate());
        expectInvalid("T11 NaN is rejected", () -> new Reading(1, Double.NaN, 5, 1, 1, 100).validate());

        ReadingService parser = new ReadingService(null, calc, null, null);
        expectInvalid("T12 CSV line with text instead of a number is rejected", () -> parser.addReading("1,abc,5,1,1,100"));
        expectInvalid("T13 CSV line with too few values is rejected", () -> parser.addReading("1,7,5"));
        expectInvalid("T14 blank CSV line is rejected", () -> parser.addReading("   "));

        // ---- text helpers ----
        check("T15 title-case conversion", "Sankey Tank".equals(TextUtil.toTitleCase("  sankey TANK ")));
        check("T16 phone validation", TextUtil.isValidPhone("9876543210") && !TextUtil.isValidPhone("12345")
                && !TextUtil.isValidPhone("98765abcde"));
        check("T17 CSV escaping", "\"a,b\"".equals(TextUtil.csvEscape("a,b")) && "plain".equals(TextUtil.csvEscape("plain")));

        // ---- generator + recommendations ----
        check("T18 clean factor (0.04) averages out to Excellent/Good",
                averageGrade(calc, 0.04).ordinal() <= QualityGrade.GOOD.ordinal());
        check("T19 polluted factor (0.9) averages out to Critical", averageGrade(calc, 0.9) == QualityGrade.CRITICAL);

        polluted.setWqi(pollutedWqi);
        polluted.setGrade(calc.gradeFor(pollutedWqi));
        RecommendationEngine engine = new RecommendationEngine();
        check("T20 recommendations list every failing parameter plus the Critical advice",
                engine.recommend(polluted).size() == 6);
        ideal.setWqi(0);
        ideal.setGrade(QualityGrade.EXCELLENT);
        check("T21 clean reading gets the 'continue monitoring' advice",
                engine.recommend(ideal).get(0).startsWith("All parameters are within limits"));

        // ---- OOP ----
        WaterBody lake = new Lake("Test Lake", 10, "Somewhere", "East");
        WaterBody pond = new Pond("Test Pond", 1, "Somewhere", "East");
        check("T22 polymorphic monitoring interval (Lake 7 days, Pond 14 days)",
                lake.getMonitoringIntervalDays() == 7 && pond.getMonitoringIntervalDays() == 14
                        && WaterBody.getObjectsCreated() >= 2);

        // ---- threads: synchronized counters must not lose updates ----
        SensorSimulator.Stats stats = new SensorSimulator.Stats();
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            Thread th = new Thread(() -> { for (int i = 0; i < 2000; i++) stats.record(i % 2 == 0); });
            threads.add(th);
            th.start();
        }
        for (Thread th : threads) th.join();
        check("T23 8 threads x 2000 updates give exactly 16000 readings and 8000 alerts",
                stats.summary().startsWith("16000 readings saved, 8000 with alerts"));

        // ---- security: hashing, roles, sessions ----
        String h1 = PasswordHasher.hash("Secret123");
        String h2 = PasswordHasher.hash("Secret123");
        check("T24 password hash verifies, wrong password fails, same password gets different salts",
                PasswordHasher.verify("Secret123", h1) && !PasswordHasher.verify("secret123", h1) && !h1.equals(h2)
                        && !h1.contains("Secret123"));
        check("T25 password strength rules",
                PasswordHasher.checkStrength("short1") != null && PasswordHasher.checkStrength("onlyletters") != null
                        && PasswordHasher.checkStrength("12345678") != null && PasswordHasher.checkStrength("Good1234") == null);
        check("T26 corrupted hash never verifies", !PasswordHasher.verify("x", "garbage") && !PasswordHasher.verify("x", null));
        check("T27 role matrix: admin all, inspector no user mgmt, volunteer own tasks only, citizen reports only",
                Role.ADMIN.can(Permission.MANAGE_USERS) && !Role.INSPECTOR.can(Permission.MANAGE_USERS)
                        && Role.INSPECTOR.can(Permission.ADD_READING) && !Role.VOLUNTEER.can(Permission.ADD_READING)
                        && Role.VOLUNTEER.can(Permission.UPDATE_OWN_TASKS) && !Role.VOLUNTEER.can(Permission.MANAGE_TASKS)
                        && Role.CITIZEN.can(Permission.REPORT_INCIDENT) && !Role.CITIZEN.can(Permission.MANAGE_LAKES));

        Session.end();
        boolean deniedSignedOut = false;
        try { Session.require(Permission.VIEW_DASHBOARD); } catch (AccessDeniedException e) { deniedSignedOut = true; }
        check("T28 nothing is allowed when nobody is signed in", deniedSignedOut);

        Session.start(new User("citizen1", "Chitra Citizen", null, Role.CITIZEN));
        boolean deniedCitizen = false;
        try { Session.require(Permission.MANAGE_LAKES); } catch (AccessDeniedException e) { deniedCitizen = true; }
        boolean allowedCitizen = true;
        try { Session.require(Permission.REPORT_INCIDENT); } catch (AccessDeniedException e) { allowedCitizen = false; }
        check("T29 a citizen is blocked from managing lakes but may report incidents", deniedCitizen && allowedCitizen);

        User disabled = new User("old", "Old User", null, Role.ADMIN);
        disabled.setActive(false);
        check("T30 a disabled account has no permissions", !disabled.can(Permission.VIEW_DASHBOARD));
        check("T31 initials for the header avatar", "CC".equals(new User("c", "chitra citizen", null, Role.CITIZEN).getInitials()));
        Session.end();

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static QualityGrade averageGrade(QualityCalculator calc, double factor) {
        Random rnd = new Random(7);
        double sum = 0;
        int n = 200;
        for (int i = 0; i < n; i++) {
            Reading r = ReadingGenerator.generate(1, factor, rnd, LocalDateTime.now());
            sum += calc.calculateWqi(r.toParameters());
        }
        return calc.gradeFor(sum / n);
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static void expectInvalid(String name, Throwing action) {
        try {
            action.run();
            check(name, false);
        } catch (InvalidReadingException e) {
            check(name, true);
        } catch (Exception e) {
            check(name + " (wrong exception: " + e + ")", false);
        }
    }
}
