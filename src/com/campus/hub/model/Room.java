package com.campus.hub.model;

import java.io.Serializable;
import java.util.Objects;

/** A teaching room. */
public class Room implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private int capacity;
    private RoomType type;

    public Room(String id, String name, int capacity, RoomType type) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
        this.type = type;
    }

    public boolean fits(int students) {
        return capacity >= students;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public RoomType getType() {
        return type;
    }

    public void setType(RoomType type) {
        this.type = type;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Room && ((Room) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
