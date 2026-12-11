package com.aquveillance.service;

import com.aquveillance.dao.ActivityDao;
import com.aquveillance.dao.IncidentDao;
import com.aquveillance.dao.LakeDao;
import com.aquveillance.dao.ReadingDao;
import com.aquveillance.dao.StationDao;
import com.aquveillance.dao.TaskDao;
import com.aquveillance.dao.UserDao;
import com.aquveillance.dao.VolunteerDao;

/** Wires every DAO and service together once so all screens share the same objects. */
public class AppContext {
    public final LakeDao lakes = new LakeDao();
    public final StationDao stations = new StationDao();
    public final ReadingDao readings = new ReadingDao();
    public final IncidentDao incidents = new IncidentDao();
    public final TaskDao tasks = new TaskDao();
    public final VolunteerDao volunteers = new VolunteerDao();
    public final UserDao users = new UserDao();
    public final ActivityDao activity = new ActivityDao();

    public final AuditService audit = new AuditService(activity);
    public final AuthService auth = new AuthService(users, audit);
    public final IncidentService incidentService = new IncidentService(incidents, audit);
    public final ReadingService readingService;
    public final LakeAnalytics analytics;
    public final ReportService reports = new ReportService();
    public final RecommendationEngine recommendations = new RecommendationEngine();
    public final SensorSimulator simulator;

    public AppContext() {
        this.readingService = new ReadingService(readings, QualityCalculator.standard(), stations, incidents);
        this.analytics = new LakeAnalytics(lakes, readings);
        this.simulator = new SensorSimulator(readingService);
    }
}
