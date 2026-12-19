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
