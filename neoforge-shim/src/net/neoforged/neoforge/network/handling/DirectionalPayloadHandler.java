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

/** Sends a payload to one handler on the server side and another on the client side. */
public class DirectionalPayloadHandler<T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> implements IPayloadHandler<T> {

    private final IPayloadHandler<T> clientHandler;
    private final IPayloadHandler<T> serverHandler;

    public DirectionalPayloadHandler(IPayloadHandler<T> clientHandler, IPayloadHandler<T> serverHandler) {
        this.clientHandler = clientHandler;
        this.serverHandler = serverHandler;
    }

    public IPayloadHandler<T> clientHandler() {
        return clientHandler;
    }

    public IPayloadHandler<T> serverHandler() {
        return serverHandler;
    }

    @Override
    public void handle(T payload, IPayloadContext context) {
        IPayloadHandler<T> handler = serverHandler != null ? serverHandler : clientHandler;
        if (handler != null) {
            handler.handle(payload, context);
        }
    }
}
