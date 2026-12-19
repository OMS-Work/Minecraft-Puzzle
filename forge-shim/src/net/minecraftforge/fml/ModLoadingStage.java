/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.fml;

/**
 * Loading stage of a Forge mod container (mirrors {@code net.minecraftforge.fml.ModLoadingStage}
 * from fmlcore-1.21.1-52.1.21.jar).
 *
 * <p>The Puzzle shim drives a single-threaded loader, so the stage transitions are not actually
 * tracked step by step; {@link ModContainer#getCurrentState()} exposes a best-effort stage. The
 * deferred-work-queue wiring and per-stage parallel dispatch of real Forge are not modelled here.</p>
 */
public enum ModLoadingStage {
    ERROR,
    VALIDATE,
    CONSTRUCT,
    COMMON_SETUP,
    SIDED_SETUP,
    ENQUEUE_IMC,
    PROCESS_IMC,
    COMPLETE,
    DONE
}
