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
package net.neoforged.neoforge.client.model.data;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Immutable container for data passed from block entities to baked models. */
public final class ModelData {
    public static final ModelData EMPTY = builder().build();

    private final Map<ModelProperty<?>, Object> properties;
    private Set<ModelProperty<?>> propertySetView;

    private ModelData(Map<ModelProperty<?>, Object> properties) {
        this.properties = properties;
    }

    public Set<ModelProperty<?>> getProperties() {
        if (propertySetView == null) {
            propertySetView = Collections.unmodifiableSet(properties.keySet());
        }
        return propertySetView;
    }

    public Map<?, ?> getAll() {
        return properties;
    }

    public boolean has(ModelProperty<?> property) {
        return properties.containsKey(property);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(ModelProperty<T> property) {
        return (T) properties.get(property);
    }

    public Builder derive() {
        return new Builder(this);
    }

    public static Builder builder() {
        return new Builder(null);
    }

    public static <T> ModelData of(ModelProperty<T> property, T value) {
        if (!property.test(value)) {
            throw new IllegalStateException("The provided value is invalid for this property.");
        }
        Map<ModelProperty<?>, Object> map = new IdentityHashMap<>(1);
        map.put(property, value);
        return new ModelData(map);
    }

    public static final class Builder {
        private final Map<ModelProperty<?>, Object> properties;

        private Builder(ModelData parent) {
            this.properties = parent == null ? new IdentityHashMap<>() : new IdentityHashMap<>(parent.properties);
        }

        public <T> Builder with(ModelProperty<T> property, T value) {
            if (!property.test(value)) {
                throw new IllegalStateException("The provided value is invalid for this property.");
            }
            properties.put(property, value);
            return this;
        }

        public ModelData build() {
            return new ModelData(properties);
        }
    }
}
