package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Volunteer;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VolunteerDao extends BaseDao implements Repository<Volunteer, Integer> {

    @Override
    public Volunteer add(Volunteer v) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO volunteer (name, phone, area) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.getName());
            ps.setString(2, v.getPhone());
            ps.setString(3, v.getArea());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) v.setId(keys.getInt(1));
            }
            return v;
        } catch (SQLException e) {
            throw translate(e, "register volunteer '" + v.getName() + "'");
        }
    }

    @Override
    public Optional<Volunteer> findById(Integer id) throws DataAccessException {
        for (Volunteer v : findAll()) {
            if (v.getId() == id) return Optional.of(v);
        }
        return Optional.empty();
    }

    @Override
    public List<Volunteer> findAll() throws DataAccessException {
        List<Volunteer> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT volunteer_id, name, phone, area FROM volunteer ORDER BY name")) {
            while (rs.next()) {
                list.add(new Volunteer(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            }
        } catch (SQLException e) {
            throw translate(e, "load volunteers");
        }
        return list;
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM volunteer WHERE volunteer_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete volunteer " + id);
        }
    }
}
