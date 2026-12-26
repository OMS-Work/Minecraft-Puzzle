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
package net.neoforged.neoforge.common.extensions;

import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Minimal NeoForge common packet listener extension. */
public interface ICommonPacketListener extends PacketListener {

    /** Sends a raw protocol packet. No-op in the shim. */
    default void send(Packet<?> packet) {
    }

    /** Sends a custom payload to the other side. Implemented by the real listener where available. */
    default void send(CustomPacketPayload payload) {
    }

    /** Sends a bundle delimiter / raw buffer payload. No-op in the shim. */
    default void send(ByteBuf buf, Consumer<ByteBuf> listener) {
    }

    /** Disconnects this listener's connection. No-op in the shim. */
    default void disconnect(Component reason) {
    }

    /** Called when the connection is torn down. No-op in the shim. */
    default void handleDisconnection() {
    }

    /** @return the underlying connection, or {@code null} when unavailable. */
    default Connection getConnection() {
        return null;
    }

    /** @return whether the remote side negotiated a channel with this id. */
    default boolean hasChannel(ResourceLocation channel) {
        return true;
    }

    /** @return whether the remote side negotiated a channel with this payload type. */
    default boolean hasChannel(CustomPacketPayload.Type<?> type) {
        return true;
    }
}
