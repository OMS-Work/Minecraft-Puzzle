/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
