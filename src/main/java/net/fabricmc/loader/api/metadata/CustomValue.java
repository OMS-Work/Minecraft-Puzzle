/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
