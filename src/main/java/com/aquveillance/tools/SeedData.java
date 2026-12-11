package com.aquveillance.tools;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Reading;
import com.aquveillance.model.Role;
import com.aquveillance.model.Volunteer;
import com.aquveillance.model.Station;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.ReadingGenerator;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * One-time helper: fills the database with ILLUSTRATIVE weekly readings for the sample lakes
 * (run after sql/schema.sql). Run:  java com.aquveillance.tools.SeedData
 */
public class SeedData {
    private static final int WEEKS = 8;

    public static void main(String[] args) throws AquveillanceException {
        AppContext ctx = new AppContext();
        seedReadings(ctx);
        seedUsers(ctx);
    }

    /** Demo accounts (one per role). Change or delete these before any real use. */
    private static void seedUsers(AppContext ctx) throws AquveillanceException {
        if (ctx.users.count() > 0) {
            System.out.println("User accounts already exist - skipping demo accounts.");
            return;
        }
        ctx.auth.createFirstAdmin("admin", "Aditi Admin", "admin@aquveillance.local", "Admin@123");
        ctx.auth.login("admin", "Admin@123");              // the admin creates the other accounts
        Integer volunteerId = null;
        for (Volunteer v : ctx.volunteers.findAll()) {
            if (v.getName().startsWith("Ananya")) volunteerId = v.getId();
        }
        ctx.auth.createUser("inspector", "Ishaan Inspector", "inspector@aquveillance.local", Role.INSPECTOR, null, "Inspect@123");
        ctx.auth.createUser("volunteer", "Ananya Rao", "volunteer@aquveillance.local", Role.VOLUNTEER, volunteerId, "Volunteer@123");
        ctx.auth.createUser("citizen", "Chitra Citizen", "citizen@aquveillance.local", Role.CITIZEN, null, "Citizen@123");
        ctx.auth.logout();
        System.out.println("Created demo accounts:");
        System.out.println("  admin      / Admin@123      (Administrator)");
        System.out.println("  inspector  / Inspect@123    (Inspector)");
        System.out.println("  volunteer  / Volunteer@123  (Volunteer, linked to Ananya Rao)");
        System.out.println("  citizen    / Citizen@123    (Citizen)");
    }

    private static void seedReadings(AppContext ctx) throws AquveillanceException {
        if (ctx.readings.count() > 0) {
            System.out.println("Readings already exist - skipping readings.");
            return;
        }
        Map<String, Double> pollution = new HashMap<>();
        pollution.put("Bellandur Lake", 0.95);
        pollution.put("Varthur Lake", 0.85);
        pollution.put("Ulsoor Lake", 0.30);
        pollution.put("Hebbal Lake", 0.27);
        pollution.put("Sankey Tank", 0.15);
        pollution.put("Madiwala Lake", 0.40);
        pollution.put("Agara Lake", 0.42);
        pollution.put("Lalbagh Lake", 0.04);

        Random rnd = new Random(2026);
        int saved = 0;
        for (Station st : ctx.stations.findAll()) {
            double base = pollution.getOrDefault(st.getLakeName(), 0.5);
            for (int w = WEEKS; w >= 0; w--) {
                double factor = Math.min(1.0, Math.max(0.01, base + rnd.nextGaussian() * 0.03));
                LocalDateTime when = LocalDateTime.now().minusWeeks(w).withHour(9).withMinute(30).withSecond(0).withNano(0);
                Reading r = ReadingGenerator.generate(st.getId(), factor, rnd, when);
                ctx.readingService.addReading(r);
                saved++;
            }
        }
        System.out.println("Seeded " + saved + " illustrative readings.");
    }
}
