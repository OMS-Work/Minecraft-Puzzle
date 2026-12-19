/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.network;

import net.minecraft.resources.ResourceLocation;

/**
 * Forge {@code SimpleChannel} stub (1.21.1 shape).
 *
 * <p>Conformance skeleton only: the channel records its name and protocol version. Message codec
 * registration, send/receive handlers and the actual payload round-trip are not bridged yet; runtime
 * behavior is unverified. See the matching Tier A {@code probe-network} probe.json assertion.</p>
 */
public final class SimpleChannel {

    private final ResourceLocation name;
    private final String protocolVersion;

    SimpleChannel(ResourceLocation name, String protocolVersion) {
        this.name = name;
        this.protocolVersion = protocolVersion;
    }

    public ResourceLocation getName() {
        return name;
    }

    public String getProtocolVersion() {
        return protocolVersion;
    }

    @Override
    public String toString() {
        return "SimpleChannel[" + name + "]";
    }
}
