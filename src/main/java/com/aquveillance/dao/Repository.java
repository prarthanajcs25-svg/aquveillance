package com.aquveillance.dao;

import com.aquveillance.exceptions.DataAccessException;

import java.util.List;
import java.util.Optional;

/** Generic CRUD contract implemented by every DAO (T = entity type, ID = primary-key type). */
public interface Repository<T, ID> {
    T add(T item) throws DataAccessException;
    Optional<T> findById(ID id) throws DataAccessException;
    List<T> findAll() throws DataAccessException;
    boolean delete(ID id) throws DataAccessException;

    default boolean update(T item) throws DataAccessException {
        throw new UnsupportedOperationException("update is not supported for this entity");
    }
}
