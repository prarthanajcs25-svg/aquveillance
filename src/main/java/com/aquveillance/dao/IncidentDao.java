package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Incident;
import com.aquveillance.model.IncidentType;
import com.aquveillance.model.Severity;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IncidentDao extends BaseDao implements Repository<Incident, Integer> {
    private static final String SELECT =
            "SELECT i.incident_id, i.lake_id, i.incident_type, i.severity, i.description, i.reported_on, " +
            "i.resolved, i.reported_by, l.name AS lake_name, u.full_name AS reporter FROM incident i " +
            "JOIN lake l ON i.lake_id = l.lake_id LEFT JOIN app_user u ON i.reported_by = u.user_id ";

    @Override
    public Incident add(Incident inc) throws DataAccessException {
        String sql = "INSERT INTO incident (lake_id, incident_type, severity, description, reported_on, resolved, reported_by) " +
                     "VALUES (?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, inc.getLakeId());
            ps.setString(2, inc.getType().name());
            ps.setString(3, inc.getSeverity().name());
            ps.setString(4, inc.getDescription());
            ps.setDate(5, Date.valueOf(inc.getReportedOn()));
            ps.setBoolean(6, inc.isResolved());
            setNullableInt(ps, 7, inc.getReportedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) inc.setId(keys.getInt(1));
            }
            return inc;
        } catch (SQLException e) {
            throw translate(e, "report the incident");
        }
    }

    @Override
    public Optional<Incident> findById(Integer id) throws DataAccessException {
        List<Incident> list = query(SELECT + "WHERE i.incident_id = ?", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Incident> findAll() throws DataAccessException {
        return query(SELECT + "ORDER BY i.resolved ASC, i.reported_on DESC, i.incident_id DESC", null);
    }

    public List<Incident> findByReporter(int userId) throws DataAccessException {
        return query(SELECT + "WHERE i.reported_by = ? ORDER BY i.reported_on DESC, i.incident_id DESC", userId);
    }

    public List<Incident> findOpen() throws DataAccessException {
        return query(SELECT + "WHERE i.resolved = FALSE ORDER BY i.reported_on DESC", null);
    }

    /** True when the lake already has an unresolved incident of this type. */
    public boolean existsOpen(int lakeId, IncidentType type) throws DataAccessException {
        String sql = "SELECT COUNT(*) FROM incident WHERE lake_id = ? AND incident_type = ? AND resolved = FALSE";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, lakeId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw translate(e, "check open incidents");
        }
    }

    public int countOpen() throws DataAccessException {
        return findOpen().size();
    }

    @Override
    public boolean update(Incident inc) throws DataAccessException {
        String sql = "UPDATE incident SET incident_type=?, severity=?, description=?, resolved=? WHERE incident_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, inc.getType().name());
            ps.setString(2, inc.getSeverity().name());
            ps.setString(3, inc.getDescription());
            ps.setBoolean(4, inc.isResolved());
            ps.setInt(5, inc.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "update incident " + inc.getId());
        }
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM incident WHERE incident_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete incident " + id);
        }
    }

    private List<Incident> query(String sql, Integer param) throws DataAccessException {
        List<Incident> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Incident inc = new Incident(rs.getInt("incident_id"), rs.getInt("lake_id"),
                            IncidentType.valueOf(rs.getString("incident_type")),
                            Severity.valueOf(rs.getString("severity")),
                            rs.getString("description"), rs.getDate("reported_on").toLocalDate(),
                            rs.getBoolean("resolved"), rs.getString("lake_name"));
                    int by = rs.getInt("reported_by");
                    inc.setReporter(rs.wasNull() ? null : by, rs.getString("reporter"));
                    list.add(inc);
                }
            }
        } catch (SQLException e) {
            throw translate(e, "load incidents");
        }
        return list;
    }
}
