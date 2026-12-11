package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.ActivityEntry;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ActivityDao extends BaseDao {

    public void add(Integer userId, String username, String action, String details) throws DataAccessException {
        String sql = "INSERT INTO activity_log (user_id, username, action, details, logged_at) VALUES (?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableInt(ps, 1, userId);
            ps.setString(2, username);
            ps.setString(3, action);
            ps.setString(4, details == null ? null : (details.length() > 255 ? details.substring(0, 255) : details));
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e, "write the activity log");
        }
    }

    public List<ActivityEntry> findRecent(int limit) throws DataAccessException {
        List<ActivityEntry> list = new ArrayList<>();
        String sql = "SELECT log_id, username, action, details, logged_at FROM activity_log "
                + "ORDER BY logged_at DESC, log_id DESC LIMIT ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ActivityEntry(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getTimestamp(5).toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw translate(e, "load the activity log");
        }
        return list;
    }
}
