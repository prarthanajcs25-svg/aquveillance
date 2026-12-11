package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Role;
import com.aquveillance.model.User;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao extends BaseDao implements Repository<User, Integer> {
    private static final String COLS =
            "user_id, username, full_name, email, role, password_hash, volunteer_id, active, created_on, last_login";

    @Override
    public User add(User u) throws DataAccessException {
        String sql = "INSERT INTO app_user (username, full_name, email, role, password_hash, volunteer_id, active, created_on) "
                + "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getFullName());
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getRole().name());
            ps.setString(5, u.getPasswordHash());
            setNullableInt(ps, 6, u.getVolunteerId());
            ps.setBoolean(7, u.isActive());
            ps.setTimestamp(8, Timestamp.valueOf(u.getCreatedOn()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) u.setId(keys.getInt(1));
            }
            return u;
        } catch (SQLException e) {
            throw translate(e, "create user '" + u.getUsername() + "'");
        }
    }

    @Override
    public Optional<User> findById(Integer id) throws DataAccessException {
        List<User> list = query("SELECT " + COLS + " FROM app_user WHERE user_id = ?", id, null);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<User> findByUsername(String username) throws DataAccessException {
        List<User> list = query("SELECT " + COLS + " FROM app_user WHERE username = ?", null, username);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<User> findAll() throws DataAccessException {
        return query("SELECT " + COLS + " FROM app_user ORDER BY role, full_name", null, null);
    }

    public int count() throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM app_user")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw translate(e, "count users");
        }
    }

    public int countActiveAdmins() throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM app_user WHERE role = 'ADMIN' AND active = TRUE")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw translate(e, "count administrators");
        }
    }

    @Override
    public boolean update(User u) throws DataAccessException {
        String sql = "UPDATE app_user SET full_name=?, email=?, role=?, volunteer_id=?, active=? WHERE user_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getRole().name());
            setNullableInt(ps, 4, u.getVolunteerId());
            ps.setBoolean(5, u.isActive());
            ps.setInt(6, u.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "update user '" + u.getUsername() + "'");
        }
    }

    public boolean updatePassword(int userId, String newHash) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE app_user SET password_hash = ? WHERE user_id = ?")) {
            ps.setString(1, newHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "change the password");
        }
    }

    public void touchLogin(int userId) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE app_user SET last_login = ? WHERE user_id = ?")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e, "record the login time");
        }
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM app_user WHERE user_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete user " + id);
        }
    }

    private List<User> query(String sql, Integer intParam, String textParam) throws DataAccessException {
        List<User> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (intParam != null) ps.setInt(1, intParam);
            if (textParam != null) ps.setString(1, textParam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw translate(e, "load users");
        }
        return list;
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User(rs.getString("username"), rs.getString("full_name"), rs.getString("email"),
                Role.valueOf(rs.getString("role")));
        u.setId(rs.getInt("user_id"));
        u.setPasswordHash(rs.getString("password_hash"));
        int vid = rs.getInt("volunteer_id");
        u.setVolunteerId(rs.wasNull() ? null : vid);
        u.setActive(rs.getBoolean("active"));
        u.setCreatedOn(rs.getTimestamp("created_on").toLocalDateTime());
        Timestamp last = rs.getTimestamp("last_login");
        u.setLastLogin(last == null ? null : last.toLocalDateTime());
        return u;
    }
}
