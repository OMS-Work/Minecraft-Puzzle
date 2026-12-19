/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.spi;

/**
 * How a platform's registry semantics work (forge-block refactor plan §3.5, RegistryService):
 *
 * <ul>
 *   <li>{@link #STAGED} — registrations are collected by {@code DeferredRegister}/{@code RegistryObject}
 *       and flushed in batches by registry events, then frozen (Forge / NeoForge).</li>
 *   <li>{@link #EAGER} — registrations happen immediately inside entrypoints while the registration
 *       window is open (Fabric / native Puzzle format).</li>
 * </ul>
 */
public enum RegistryMode {
    STAGED,
    EAGER
}