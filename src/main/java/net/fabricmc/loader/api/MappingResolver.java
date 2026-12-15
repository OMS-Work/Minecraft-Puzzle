/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

/** Mapping resolver: Puzzle runs on Mojmap, so names usually need no remapping. */
public interface MappingResolver {

    String getCurrentNamespace();

    default String mapClassName(String namespace, String className) {
        return className;
    }

    default String mapMethodName(String namespace, String owner, String name, String descriptor) {
        return name;
    }

    default String mapFieldName(String namespace, String owner, String name, String descriptor) {
        return name;
    }
}
