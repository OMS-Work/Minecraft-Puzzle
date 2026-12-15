/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.extensions;

/**
 * Marker counterpart of NeoForge's {@code IAbstractMinecartExtension}. NeoForge mixins graft this interface onto vanilla
 * classes; the type has to exist so the verifier accepts the grafted class, while Puzzle supplies
 * the behaviour through its own compat patches.
 */
public interface IAbstractMinecartExtension {
}
