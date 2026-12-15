/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
