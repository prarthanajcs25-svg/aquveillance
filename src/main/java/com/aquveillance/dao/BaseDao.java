package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.exceptions.DuplicateEntryException;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

/** Shared helpers for all JDBC DAOs. */
abstract class BaseDao {

    /** Converts a low-level SQLException into a friendly application exception. */
    protected static DataAccessException translate(SQLException e, String action) {
        switch (e.getErrorCode()) {
            case 1062:
                return new DuplicateEntryException("Cannot " + action + ": a record with the same unique value already exists.", e);
            case 1451:
                return new DataAccessException("Cannot " + action + ": other records still depend on it.", e);
            case 1452:
                return new DataAccessException("Cannot " + action + ": the referenced record does not exist.", e);
            default:
                return new DataAccessException("Database error while trying to " + action + ": " + e.getMessage(), e);
        }
    }

    protected static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) ps.setNull(index, Types.INTEGER); else ps.setInt(index, value);
    }

    protected static void setNullableDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DATE); else ps.setDate(index, java.sql.Date.valueOf(value));
    }
}
