/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.common.asm.enumextension;

/**
 * Marker interface for enums that mods may extend. Puzzle honours the NeoForge extensible-enum
 * contract declared in {@code META-INF/enumextensions.json} and materialises the constants at
 * bootstrap time (see {@code dev.puzzle.boot.EnumExtensionLoader}).
 */
public interface IExtensibleEnum {
}
