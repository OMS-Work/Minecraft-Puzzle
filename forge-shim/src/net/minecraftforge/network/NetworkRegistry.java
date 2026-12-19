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
 * Forge {@code NetworkRegistry} stub (1.21.1 shape).
 *
 * <p>Conformance skeleton: {@link ChannelBuilder} reproduces the
 * {@code NetworkRegistry.ChannelBuilder.named(rl).networkProtocolVersion("1").simpleChannel()}
 * entry point used by Tier A probes. The builder's accepted-version guards are no-ops; the produced
 * {@link SimpleChannel} does not encode/decode payloads yet. Runtime behavior is unverified.</p>
 */
public final class NetworkRegistry {

    private NetworkRegistry() {
    }

    /** Forge channel builder (1.21.1 shape). */
    public static final class ChannelBuilder {

        private final ResourceLocation name;
        private String protocolVersion = "1";

        private ChannelBuilder(ResourceLocation name) {
            this.name = name;
        }

        public static ChannelBuilder named(ResourceLocation name) {
            return new ChannelBuilder(name);
        }

        public ChannelBuilder networkProtocolVersion(String version) {
            this.protocolVersion = version;
            return this;
        }

        public ChannelBuilder clientAcceptedVersions(String version) {
            return this;
        }

        public ChannelBuilder serverAcceptedVersions(String version) {
            return this;
        }

        public SimpleChannel simpleChannel() {
            return new SimpleChannel(name, protocolVersion);
        }
    }
}
