/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
