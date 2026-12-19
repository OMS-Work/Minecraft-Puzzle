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

import net.fabricmc.loader.api.Version;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Source-compatible subset of Fabric's ModMetadata; unknown values return safe defaults. */
public interface ModMetadata {

    default String getType() {
        return "fabric";
    }

    String getId();

    default Collection<String> getProvides() {
        return List.of();
    }

    default Version getVersion() {
        return Version.parse("1.0.0");
    }

    default ModEnvironment getEnvironment() {
        return ModEnvironment.UNIVERSAL;
    }

    default Collection<ModDependency> getDependencies() {
        return List.of();
    }

    default Collection<ModDependency> getDepends() {
        return List.of();
    }

    default Collection<ModDependency> getRecommends() {
        return List.of();
    }

    default Collection<ModDependency> getSuggests() {
        return List.of();
    }

    default Collection<ModDependency> getConflicts() {
        return List.of();
    }

    default Collection<ModDependency> getBreaks() {
        return List.of();
    }

    default String getName() {
        return getId();
    }

    default String getDescription() {
        return "";
    }

    default Collection<Person> getAuthors() {
        return List.of();
    }

    default Collection<Person> getContributors() {
        return List.of();
    }

    default ContactInformation getContact() {
        return ContactInformation.EMPTY;
    }

    default Collection<String> getLicense() {
        return List.of();
    }

    default Optional<String> getIconPath(int size) {
        return Optional.empty();
    }

    default boolean containsCustomValue(String key) {
        return false;
    }

    default CustomValue getCustomValue(String key) {
        return null;
    }

    default Map<String, CustomValue> getCustomValues() {
        return Map.of();
    }

    default boolean containsCustomElement(String key) {
        return false;
    }
}
