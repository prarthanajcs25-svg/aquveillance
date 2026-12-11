package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Station;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StationDao extends BaseDao implements Repository<Station, Integer> {
    private static final String SELECT =
            "SELECT s.station_id, s.lake_id, s.station_name, l.name AS lake_name " +
            "FROM station s JOIN lake l ON s.lake_id = l.lake_id ";

    @Override
    public Station add(Station s) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO station (lake_id, station_name) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getLakeId());
            ps.setString(2, s.getName());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) s.setId(keys.getInt(1));
            }
            return s;
        } catch (SQLException e) {
            throw translate(e, "add station '" + s.getName() + "'");
        }
    }

    @Override
    public Optional<Station> findById(Integer id) throws DataAccessException {
        List<Station> list = query(SELECT + "WHERE s.station_id = ?", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Station> findAll() throws DataAccessException {
        return query(SELECT + "ORDER BY l.name, s.station_name", null);
    }

    public List<Station> findByLake(int lakeId) throws DataAccessException {
        return query(SELECT + "WHERE s.lake_id = ? ORDER BY s.station_name", lakeId);
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM station WHERE station_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete station " + id);
        }
    }

    private List<Station> query(String sql, Integer param) throws DataAccessException {
        List<Station> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Station(rs.getInt("station_id"), rs.getInt("lake_id"),
                            rs.getString("station_name"), rs.getString("lake_name")));
                }
            }
        } catch (SQLException e) {
            throw translate(e, "load stations");
        }
        return list;
    }
}
