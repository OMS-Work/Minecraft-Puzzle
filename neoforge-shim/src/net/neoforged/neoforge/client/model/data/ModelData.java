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
