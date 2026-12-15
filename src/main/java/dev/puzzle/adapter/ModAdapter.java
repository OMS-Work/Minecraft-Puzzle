/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

import java.nio.file.Path;

/**
 * One adapter per ecosystem. Adapters are responsible for:
 * <ul>
 *   <li>recognising their metadata file,</li>
 *   <li>translating it into a {@link ModDescriptor},</li>
 *   <li>preparing the jar (remapping, extraction, patching) so the class loader can use it.</li>
 * </ul>
 * Everything after that - class loading, ordering, lifecycle - is shared by the core.
 */
public interface ModAdapter {

    Platform platform();

    /** Cheap check: does this jar belong to this adapter? Must not throw. */
    boolean matches(Path jar);

    /** Full parse + preparation. May run on a worker thread. */
    ModDescriptor read(Path jar, AdapterContext context) throws Exception;
}
