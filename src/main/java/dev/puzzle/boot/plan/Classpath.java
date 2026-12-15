/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot.plan;

import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Assembled class loader inputs: URLs to load from, the child-first class set, and nested jars. */
public record Classpath(List<URL> urls, Set<String> localClasses, List<Path> nested) {
}
