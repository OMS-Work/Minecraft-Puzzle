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

import dev.puzzle.platform.forge.family.network.InboundDispatcher;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.payload.PayloadEntry;

/**
 * Self-test hooks for the modern payload channel.
 *
 * <p>These static accessors expose the package-private {@link PayloadChannelShim} internals to the
 * standalone kernel selftests without widening the shim's public Forge API. They are not part of
 * the mod-facing contract; production code must not call them.</p>
 */
public final class PayloadChannelTestHooks {

    private PayloadChannelTestHooks() {
    }

    /** Attach a dispatcher that stands in for the main-thread scheduler during selftests. */
    public static void setTestDispatcher(InboundDispatcher dispatcher) {
        PayloadChannelShim.setTestDispatcher(dispatcher);
    }

    /** Whether the entry under the given type id was registered through {@code addMain}. */
    public static boolean isMainThreadHandler(Channel<CustomPacketPayload> channel, ResourceLocation typeId) {
        return channel instanceof PayloadChannelShim shim && shim.isMainThreadHandler(typeId);
    }

    /** Evaluate the channel's version test against the negotiated remote state. */
    public static boolean acceptsRemote(Channel<CustomPacketPayload> channel,
                                        NetworkDirection arrived, Connection connection, int remoteVersion) {
        return channel instanceof PayloadChannelShim shim
                && shim.acceptsRemote(arrived.toFamily(), connection, remoteVersion);
    }

    /** Record that the remote endpoint advertised the given channel/version on the connection. */
    public static void recordRemote(Connection connection, ResourceLocation channel, int version) {
        PayloadChannelShim.recordRemote(connection, channel, version);
    }

    /** Number of registered payload types on the channel (diagnostics / selftest). */
    public static int payloadCount(Channel<CustomPacketPayload> channel) {
        return channel instanceof PayloadChannelShim shim ? shim.payloadCount() : 0;
    }

    /** Resolve the registered entry under the given type id, if any (selftest inspection). */
    public static PayloadEntry<?, ?> entryFor(Channel<CustomPacketPayload> channel, ResourceLocation typeId) {
        return channel instanceof PayloadChannelShim shim ? shim.entryFor(typeId) : null;
    }
}
