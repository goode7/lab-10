package com.helpbridge.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic Create / Read / Update / Delete contract implemented by the DAO classes.
 *
 * @param <T> the model type stored in one table
 */
public interface CrudDao<T> {

    T create(T item);

    Optional<T> findById(int id);

    List<T> findAll();

    void update(T item);

    void delete(int id);
}
