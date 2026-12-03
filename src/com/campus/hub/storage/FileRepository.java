package com.campus.hub.storage;

import com.campus.hub.exception.DataStorageException;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;

/**
 * Keeps entities in an in-memory map and serializes the whole map to one .dat file on every change.
 * Writes go to a temp file that is then moved over the real one, so a crash never leaves half a file.
 */
public class FileRepository<T extends Serializable> implements Repository<T> {
    private final Path file;
    private final Function<T, String> idOf;
    private LinkedHashMap<String, T> cache = new LinkedHashMap<>();

    public FileRepository(Path file, Function<T, String> idOf) {
        this.file = file;
        this.idOf = idOf;
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(cache.values());
    }

    @Override
    public T findById(String id) {
        return id == null ? null : cache.get(id);
    }

    @Override
    public void save(T item) throws DataStorageException {
        cache.put(idOf.apply(item), item);
        flush();
    }

    @Override
    public boolean delete(String id) throws DataStorageException {
        boolean removed = cache.remove(id) != null;
        if (removed) {
            flush();
        }
        return removed;
    }

    /** Reads the file into the cache; a missing file means an empty repository. */
    void load() throws DataStorageException {
        LinkedHashMap<String, T> loaded = readObject(file);
        cache = loaded == null ? new LinkedHashMap<>() : loaded;
    }

    void flush() throws DataStorageException {
        writeObject(file, cache);
    }

    static void writeObject(Path target, Serializable value) throws DataStorageException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            try (OutputStream os = Files.newOutputStream(tmp); ObjectOutputStream out = new ObjectOutputStream(os)) {
                out.writeObject(value);
            }
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataStorageException("Could not write " + target + ": " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked") // the file was written by writeObject with the same type
    static <V> V readObject(Path source) throws DataStorageException {
        if (!Files.exists(source)) {
            return null;
        }
        try (InputStream is = Files.newInputStream(source); ObjectInputStream in = new ObjectInputStream(is)) {
            return (V) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new DataStorageException("Could not read " + source + ": " + e.getMessage(), e);
        }
    }
}
