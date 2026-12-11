package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.model.Reading;
import com.aquveillance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ReadingDao extends BaseDao implements Repository<Reading, Integer> {
    private static final String SELECT =
            "SELECT r.reading_id, r.station_id, r.recorded_at, r.ph, r.dissolved_oxygen, r.bod, r.turbidity, " +
            "r.tds, r.wqi, r.grade, s.station_name, s.lake_id, l.name AS lake_name " +
            "FROM reading r JOIN station s ON r.station_id = s.station_id JOIN lake l ON s.lake_id = l.lake_id ";

    @Override
    public Reading add(Reading r) throws DataAccessException {
        String sql = "INSERT INTO reading (station_id, recorded_at, ph, dissolved_oxygen, bod, turbidity, tds, wqi, grade) " +
                     "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getStationId());
            ps.setTimestamp(2, Timestamp.valueOf(r.getRecordedAt()));
            ps.setDouble(3, r.getPh());
            ps.setDouble(4, r.getDissolvedOxygen());
            ps.setDouble(5, r.getBod());
            ps.setDouble(6, r.getTurbidity());
            ps.setDouble(7, r.getTds());
            ps.setDouble(8, r.getWqi());
            ps.setString(9, r.getGrade().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) r.setId(keys.getInt(1));
            }
            return r;
        } catch (SQLException e) {
            throw translate(e, "save the reading");
        }
    }

    @Override
    public Optional<Reading> findById(Integer id) throws DataAccessException {
        List<Reading> list = query(SELECT + "WHERE r.reading_id = ?", id, null);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Reading> findAll() throws DataAccessException {
        return findRecent(1000);
    }

    public List<Reading> findRecent(int limit) throws DataAccessException {
        return query(SELECT + "ORDER BY r.recorded_at DESC, r.reading_id DESC LIMIT ?", limit, null);
    }

    /** Oldest-to-newest readings of one lake (used for the trend chart). */
    public List<Reading> findByLake(int lakeId, int limit) throws DataAccessException {
        List<Reading> list = query(SELECT + "WHERE s.lake_id = ? ORDER BY r.recorded_at DESC, r.reading_id DESC LIMIT ?",
                lakeId, limit);
        Collections.reverse(list);
        return list;
    }

    /** lakeId -> most recent reading of that lake. */
    public Map<Integer, Reading> findLatestPerLake() throws DataAccessException {
        String sql = SELECT + "WHERE r.reading_id = (SELECT r2.reading_id FROM reading r2 " +
                "JOIN station s2 ON r2.station_id = s2.station_id WHERE s2.lake_id = s.lake_id " +
                "ORDER BY r2.recorded_at DESC, r2.reading_id DESC LIMIT 1)";
        Map<Integer, Reading> map = new HashMap<>();
        for (Reading r : query(sql, null, null)) map.put(r.getLakeId(), r);
        return map;
    }

    /** Average WQI per calendar month (oldest first), e.g. "2026-11" -> 88.4. */
    public Map<String, Double> monthlyAverageWqi() throws DataAccessException {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT DATE_FORMAT(recorded_at, '%Y-%m') AS ym, AVG(wqi) AS avg_wqi FROM reading GROUP BY ym ORDER BY ym";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) map.put(rs.getString("ym"), rs.getDouble("avg_wqi"));
        } catch (SQLException e) {
            throw translate(e, "calculate monthly averages");
        }
        return map;
    }

    /** Average WQI of all readings per lake zone. */
    public Map<String, Double> averageWqiByZone() throws DataAccessException {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT l.zone, AVG(r.wqi) AS avg_wqi FROM reading r JOIN station s ON r.station_id = s.station_id " +
                     "JOIN lake l ON s.lake_id = l.lake_id GROUP BY l.zone ORDER BY avg_wqi DESC";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) map.put(rs.getString("zone"), rs.getDouble("avg_wqi"));
        } catch (SQLException e) {
            throw translate(e, "calculate zone averages");
        }
        return map;
    }

    public int count() throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM reading")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw translate(e, "count readings");
        }
    }

    @Override
    public boolean delete(Integer id) throws DataAccessException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM reading WHERE reading_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate(e, "delete reading " + id);
        }
    }

    private List<Reading> query(String sql, Integer p1, Integer p2) throws DataAccessException {
        List<Reading> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (p1 != null) ps.setInt(1, p1);
            if (p2 != null) ps.setInt(2, p2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw translate(e, "load readings");
        }
        return list;
    }

    private Reading map(ResultSet rs) throws SQLException {
        Reading r = new Reading(rs.getInt("reading_id"), rs.getInt("station_id"),
                rs.getTimestamp("recorded_at").toLocalDateTime(),
                rs.getDouble("ph"), rs.getDouble("dissolved_oxygen"), rs.getDouble("bod"),
                rs.getDouble("turbidity"), rs.getDouble("tds"), rs.getDouble("wqi"),
                QualityGrade.valueOf(rs.getString("grade")));
        r.setContext(rs.getInt("lake_id"), rs.getString("lake_name"), rs.getString("station_name"));
        return r;
    }
}
