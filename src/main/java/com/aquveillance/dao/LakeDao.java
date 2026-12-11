package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Lake;
import com.aquveillance.model.Pond;
import com.aquveillance.model.WaterBody;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LakeDao extends BaseDao implements Repository<WaterBody, Integer> {
    private static final String COLS = "lake_id, name, area_acres, location, zone, body_type";

    @Override
    public WaterBody add(WaterBody w) throws DataAccessException {
        String sql = "INSERT INTO lake (name, area_acres, location, zone, body_type) VALUES (?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, w.getName());
            ps.setDouble(2, w.getAreaAcres());
            ps.setString(3, w.getLocation());
            ps.setString(4, w.getZone());
            ps.setString(5, w.getBodyType().toUpperCase());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) w.setId(keys.getInt(1));
            }
            return w;
        } catch (SQLException e) {
            throw translate(e, "add water body '" + w.getName() + "'");
        }
    }

    @Override
    public Optional<WaterBody> findById(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM lake WHERE lake_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw translate(e, "look up water body " + id);
        }
    }

    @Override
    public List<WaterBody> findAll() throws DataAccessException {
        List<WaterBody> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT " + COLS + " FROM lake ORDER BY name")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw translate(e, "load water bodies");
        }
        return list;
    }

    @Override
    public boolean update(WaterBody w) throws DataAccessException {
        String sql = "UPDATE lake SET name=?, area_acres=?, location=?, zone=? WHERE lake_id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, w.getName());
            ps.setDouble(2, w.getAreaAcres());
            ps.setString(3, w.getLocation());
            ps.setString(4, w.getZone());
            ps.setInt(5, w.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "update water body '" + w.getName() + "'");
        }
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM lake WHERE lake_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete water body " + id);
        }
    }

    private WaterBody map(ResultSet rs) throws SQLException {
        int id = rs.getInt("lake_id");
        String name = rs.getString("name");
        double area = rs.getDouble("area_acres");
        String location = rs.getString("location");
        String zone = rs.getString("zone");
        return "POND".equalsIgnoreCase(rs.getString("body_type"))
                ? new Pond(id, name, area, location, zone)
                : new Lake(id, name, area, location, zone);
    }
}
