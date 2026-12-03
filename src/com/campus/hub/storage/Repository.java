package com.campus.hub.storage;

import com.campus.hub.exception.DataStorageException;
import java.util.List;

/** Generic CRUD access to one kind of entity (Repository pattern). */
public interface Repository<T> {
    List<T> findAll();

    T findById(String id);

    void save(T item) throws DataStorageException;

    boolean delete(String id) throws DataStorageException;
}
