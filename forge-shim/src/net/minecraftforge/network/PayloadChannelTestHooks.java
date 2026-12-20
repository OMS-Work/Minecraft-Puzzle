/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
