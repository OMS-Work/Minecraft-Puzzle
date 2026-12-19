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
