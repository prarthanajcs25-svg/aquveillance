package com.aquveillance.service;

import com.aquveillance.dao.ActivityDao;
import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.User;

/** Writes the audit trail. A failure to log never blocks the real action. */
public class AuditService {
    private final ActivityDao dao;

    public AuditService(ActivityDao dao) { this.dao = dao; }

    public void log(String action, String details) {
        User u = Session.getUser();
        log(u, action, details);
    }

    public void log(User user, String action, String details) {
        try {
            dao.add(user == null ? null : user.getId(), user == null ? "anonymous" : user.getUsername(), action, details);
        } catch (DataAccessException e) {
            System.err.println("Audit log failed: " + e.getMessage());
        }
    }
}
