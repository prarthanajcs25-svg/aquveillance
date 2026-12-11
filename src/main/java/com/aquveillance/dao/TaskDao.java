package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.CleanupTask;
import com.aquveillance.model.TaskStatus;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TaskDao extends BaseDao implements Repository<CleanupTask, Integer> {
    private static final String SELECT =
            "SELECT t.task_id, t.incident_id, t.volunteer_id, t.description, t.priority, t.notes, t.status, t.assigned_on, t.due_date, " +
            "l.name AS lake_name, i.incident_type, v.name AS volunteer_name " +
            "FROM cleanup_task t JOIN incident i ON t.incident_id = i.incident_id " +
            "JOIN lake l ON i.lake_id = l.lake_id LEFT JOIN volunteer v ON t.volunteer_id = v.volunteer_id ";

    @Override
    public CleanupTask add(CleanupTask t) throws DataAccessException {
        String sql = "INSERT INTO cleanup_task (incident_id, volunteer_id, description, status, assigned_on, due_date, priority, notes) " +
                     "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getIncidentId());
            setNullableInt(ps, 2, t.getVolunteerId());
            ps.setString(3, t.getDescription());
            ps.setString(4, t.getStatus().name());
            ps.setDate(5, Date.valueOf(t.getAssignedOn()));
            setNullableDate(ps, 6, t.getDueDate());
            ps.setString(7, t.getPriority().name());
            ps.setString(8, t.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) t.setId(keys.getInt(1));
            }
            return t;
        } catch (SQLException e) {
            throw translate(e, "create the cleanup task");
        }
    }

    @Override
    public Optional<CleanupTask> findById(Integer id) throws DataAccessException {
        List<CleanupTask> list = query(SELECT + "WHERE t.task_id = ?", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CleanupTask> findAll() throws DataAccessException {
        return query(SELECT + "ORDER BY (t.status = 'COMPLETED'), t.due_date, t.task_id", null);
    }

    public List<CleanupTask> findByVolunteer(int volunteerId) throws DataAccessException {
        return query(SELECT + "WHERE t.volunteer_id = ? ORDER BY (t.status = 'COMPLETED'), t.due_date, t.task_id", volunteerId);
    }

    @Override
    public boolean update(CleanupTask t) throws DataAccessException {
        String sql = "UPDATE cleanup_task SET volunteer_id=?, status=?, due_date=?, priority=?, notes=? WHERE task_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableInt(ps, 1, t.getVolunteerId());
            ps.setString(2, t.getStatus().name());
            setNullableDate(ps, 3, t.getDueDate());
            ps.setString(4, t.getPriority().name());
            ps.setString(5, t.getNotes());
            ps.setInt(6, t.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "update task " + t.getId());
        }
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM cleanup_task WHERE task_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete task " + id);
        }
    }

    private List<CleanupTask> query(String sql, Integer param) throws DataAccessException {
        List<CleanupTask> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int vid = rs.getInt("volunteer_id");
                    Integer volunteerId = rs.wasNull() ? null : vid;
                    Date due = rs.getDate("due_date");
                    LocalDate dueDate = due == null ? null : due.toLocalDate();
                    CleanupTask t = new CleanupTask(rs.getInt("task_id"), rs.getInt("incident_id"), volunteerId,
                            rs.getString("description"), TaskStatus.valueOf(rs.getString("status")),
                            rs.getDate("assigned_on").toLocalDate(), dueDate);
                    t.setPriority(com.aquveillance.model.Severity.valueOf(rs.getString("priority")));
                    t.setNotes(rs.getString("notes"));
                    t.setContext(rs.getString("lake_name"), rs.getString("incident_type"), rs.getString("volunteer_name"));
                    list.add(t);
                }
            }
        } catch (SQLException e) {
            throw translate(e, "load cleanup tasks");
        }
        return list;
    }
}
