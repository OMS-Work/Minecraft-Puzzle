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
package net.neoforged.neoforge.network.handling;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Wraps a payload handler so it runs on the game's main thread. */
public class MainThreadPayloadHandler<T extends CustomPacketPayload> implements IPayloadHandler<T> {

    private final IPayloadHandler<T> handler;

    public MainThreadPayloadHandler(IPayloadHandler<T> handler) {
        this.handler = handler;
    }

    @Override
    public void handle(T payload, IPayloadContext context) {
        if (handler == null) {
            return;
        }
        context.enqueueWork(() -> handler.handle(payload, context));
    }
}
