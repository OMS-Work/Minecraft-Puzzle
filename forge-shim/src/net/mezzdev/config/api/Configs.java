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
package net.mezzdev.config.api;

import net.mezzdev.config.api.schema.IConfigSchema;
import net.mezzdev.config.api.schema.builder.IConfigCategoryBuilder;
import net.mezzdev.config.api.schema.builder.IConfigSchemaBuilder;
import net.mezzdev.config.api.value.IConfigValue;
import net.mezzdev.config.api.value.builder.IConfigValueBuilder;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MezzConfig API entry point (minimal in-memory implementation for the JEI server-config path).
 *
 * <p>Triggered by JEI 19.76.1.484 bytecode: {@code Configs.forMod(String)} →
 * {@code createServerSchemaBuilder(String, String)} → {@code addCategory(String)} →
 * {@code addBoolean(String, boolean)} → {@code build()}. The boolean values keep their declared
 * defaults in memory; no file persistence or client-side schema features are implemented yet.
 * When the real MezzConfig library mod is installed its classes are loaded ahead of this fallback.</p>
 */
public final class Configs {

    private Configs() {
    }

    public static IConfigRegistration forMod(String modId) {
        return new SimpleRegistration(modId);
    }

    private static final class SimpleRegistration implements IConfigRegistration {
        private final String modId;

        private SimpleRegistration(String modId) {
            this.modId = modId;
        }

        @Override
        public IConfigSchemaBuilder createServerSchemaBuilder(String fileName, String localizationPrefix) {
            return new SimpleSchemaBuilder(modId, fileName, localizationPrefix, false);
        }

        @Override
        public IConfigSchemaBuilder createClientSchemaBuilder(String fileName, String localizationPrefix) {
            return new SimpleSchemaBuilder(modId, fileName, localizationPrefix, true);
        }
    }

    private static final class SimpleSchemaBuilder implements IConfigSchemaBuilder {
        private final String modId;
        private final String fileName;
        private final String localizationPrefix;
        private final boolean client;
        private final Map<String, IConfigValue<?>> values = new LinkedHashMap<>();
        private final List<String> categories = new ArrayList<>();

        private SimpleSchemaBuilder(String modId, String fileName, String localizationPrefix,
                                    boolean client) {
            this.modId = modId;
            this.fileName = fileName;
            this.localizationPrefix = localizationPrefix;
            this.client = client;
        }

        @Override
        public IConfigSchemaBuilder setLegacySources(List<Path> legacySources) {
            return this;
        }

        @Override
        public IConfigCategoryBuilder addCategory(String name) {
            categories.add(name);
            return new SimpleCategoryBuilder(name);
        }

        @Override
        public IConfigSchema build() {
            return new SimpleSchema(Optional.empty(), modId, fileName, localizationPrefix, client,
                    Collections.unmodifiableMap(new LinkedHashMap<>(values)),
                    Collections.unmodifiableList(new ArrayList<>(categories)));
        }

        private final class SimpleCategoryBuilder implements IConfigCategoryBuilder {
            private final String category;

            private SimpleCategoryBuilder(String category) {
                this.category = category;
            }

            @Override
            public IConfigValueBuilder addBoolean(String name, boolean defaultValue) {
                return new SimpleValueBuilder(category + "." + name, defaultValue);
            }

            private final class SimpleValueBuilder implements IConfigValueBuilder {
                private final String qualifiedName;
                private final Object defaultValue;

                private SimpleValueBuilder(String qualifiedName, Object defaultValue) {
                    this.qualifiedName = qualifiedName;
                    this.defaultValue = defaultValue;
                }

                @Override
                public IConfigValueBuilder addLegacyName(String legacyName) {
                    return this;
                }

                @Override
                public IConfigValue build() {
                    SimpleConfigValue value = new SimpleConfigValue(qualifiedName, defaultValue);
                    values.put(qualifiedName, value);
                    return value;
                }
            }
        }
    }

    private static final class SimpleSchema implements IConfigSchema {
        private final Optional<Path> path;
        @SuppressWarnings("unused")
        private final String modId;
        @SuppressWarnings("unused")
        private final String fileName;
        @SuppressWarnings("unused")
        private final String localizationPrefix;
        @SuppressWarnings("unused")
        private final boolean client;
        @SuppressWarnings("unused")
        private final Map<String, IConfigValue<?>> values;
        @SuppressWarnings("unused")
        private final List<String> categories;

        private SimpleSchema(Optional<Path> path, String modId, String fileName,
                             String localizationPrefix, boolean client,
                             Map<String, IConfigValue<?>> values, List<String> categories) {
            this.path = path;
            this.modId = modId;
            this.fileName = fileName;
            this.localizationPrefix = localizationPrefix;
            this.client = client;
            this.values = values;
            this.categories = categories;
        }

        @Override
        public Optional<Path> getPath() {
            return path;
        }
    }

    private static final class SimpleConfigValue implements IConfigValue {
        private final String name;
        private final Object defaultValue;
        private Object value;

        private SimpleConfigValue(String name, Object defaultValue) {
            this.name = name;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        @Override
        public Object get() {
            return value;
        }

        @Override
        public String toString() {
            return "ConfigValue[" + name + "=" + value + " (default " + defaultValue + ")]";
        }
    }
}