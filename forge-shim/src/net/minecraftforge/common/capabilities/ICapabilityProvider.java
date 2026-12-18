/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.common.capabilities;

/**
 * Shape stub of Forge's {@code ICapabilityProvider}.
 *
 * <p>The real interface exposes {@code getCapability(Capability, Direction)} returning a
 * {@code LazyOptional}; the capability registry, {@code Capability} tokens and
 * {@code LazyOptional} are not bridged in this lane. This marker exists so the Forge attachment
 * event shapes link and compile; providers registered through the event are not dispatched to any
 * backing store yet.</p>
 */
public interface ICapabilityProvider {
}
