package com.aquveillance.tools;

import com.aquveillance.exceptions.InvalidReadingException;
import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Reading;
import com.aquveillance.service.AppContext;

import java.util.List;

/** Quick console check of the back end (no GUI): ranking, one manual reading, validation error. */
public class ConsoleDemo {
    public static void main(String[] args) throws AquveillanceException {
        AppContext ctx = new AppContext();
        List<LakeStatus> statuses = ctx.analytics.getLakeStatuses();
        System.out.println(ctx.reports.buildTextReport(statuses, ctx.analytics.gradeDistribution(statuses),
                ctx.analytics.averageWqi(statuses), ctx.incidents.countOpen(), ctx.readings.count()));

        Reading r = ctx.readingService.addReading(1, 9.1, 0.8, 30, 45, 1100);
        System.out.println("Manual reading -> WQI " + r.getWqi() + " " + r.getGrade());
        System.out.println("Alerts: " + r.getAlerts());
        System.out.println("Advice: " + ctx.recommendations.recommend(r));

        try {
            ctx.readingService.addReading(1, 15, 5, 1, 1, 100);
        } catch (InvalidReadingException e) {
            System.out.println("Validation works: " + e.getMessage());
        }
    }
}
