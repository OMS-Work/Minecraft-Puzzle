/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.extensions.common;

import net.neoforged.neoforge.fluids.FluidType;

/** Client fluid type extensions. */
public interface IClientFluidTypeExtensions {

    static IClientFluidTypeExtensions of(FluidType type) {
        return new IClientFluidTypeExtensions() {
        };
    }
}
