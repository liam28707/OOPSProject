package com.campus.hub.model;

/** Something that can be written out as CSV text. */
@FunctionalInterface
public interface Exportable {
    String toCsv();
}
