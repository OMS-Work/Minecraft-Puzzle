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
