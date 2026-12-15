/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api.metadata;

public interface CustomValue {

    CvType getType();

    default String getAsString() {
        throw new UnsupportedOperationException();
    }

    default Number getAsNumber() {
        throw new UnsupportedOperationException();
    }

    default boolean getAsBoolean() {
        throw new UnsupportedOperationException();
    }

    default CvArray getAsArray() {
        throw new UnsupportedOperationException();
    }

    default CvObject getAsObject() {
        throw new UnsupportedOperationException();
    }

    interface CvArray extends CustomValueArray, CustomValue, Iterable<CustomValue> {
        @Override
        default java.util.Iterator<CustomValue> iterator() {
            return getValues().iterator();
        }
    }

    interface CvObject extends CustomValue, Iterable<java.util.Map.Entry<String, CustomValue>> {
        java.util.Map<String, CustomValue> asMap();

        java.util.Collection<String> keySet();

        CustomValue get(String key);

        default boolean containsKey(String key) {
            return get(key) != null;
        }

        default int size() {
            return asMap().size();
        }

        @Override
        default java.util.Iterator<java.util.Map.Entry<String, CustomValue>> iterator() {
            return asMap().entrySet().iterator();
        }
    }

    enum CvType {
        OBJECT,
        ARRAY,
        STRING,
        NUMBER,
        BOOLEAN,
        NULL
    }
}
