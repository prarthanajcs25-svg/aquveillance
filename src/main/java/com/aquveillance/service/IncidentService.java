package com.aquveillance.service;

import com.aquveillance.dao.IncidentDao;
import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.exceptions.InvalidIncidentException;
import com.aquveillance.model.Incident;
import com.aquveillance.model.IncidentType;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Severity;
import com.aquveillance.model.User;
import com.aquveillance.model.WaterBody;
import com.aquveillance.util.TextUtil;

/** Validates and stores incident reports made by the signed-in user. */
public class IncidentService {
    private final IncidentDao incidentDao;
    private final AuditService audit;

    public IncidentService(IncidentDao incidentDao, AuditService audit) {
        this.incidentDao = incidentDao;
        this.audit = audit;
    }

    public Incident report(WaterBody lake, IncidentType type, Severity severity, String text)
            throws InvalidIncidentException, DataAccessException, AccessDeniedException {
        Session.require(Permission.REPORT_INCIDENT);
        if (lake == null || type == null || severity == null || TextUtil.isBlank(text)) {
            throw new InvalidIncidentException("Choose a lake, an incident type and add a description.");
        }
        String clean = text.trim();
        if (clean.length() > 255) {
            throw new InvalidIncidentException("Description must be 255 characters or fewer (now " + clean.length() + ").");
        }
        User me = Session.getUser();
        Incident incident = new Incident(lake.getId(), type, severity, clean);
        incident.setReporter(me.getId(), me.getFullName());
        incidentDao.add(incident);
        audit.log("REPORT_INCIDENT", lake.getName() + " / " + type.getLabel());
        return incident;
    }
}
