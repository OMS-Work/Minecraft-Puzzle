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
package net.darkhax.bookshelf.common.api.registry.register;

import java.util.function.Consumer;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.darkhax.bookshelf.common.api.network.IPacket;

/**
 * Puzzle fallback for the Bookshelf packet registrar record.
 */
public record RegisterPacket(String owner, Consumer<IPacket<?>> registerFunc) {

    public <T extends CustomPacketPayload> IPacket<T> add(IPacket<T> packet) {
        return packet;
    }
}
