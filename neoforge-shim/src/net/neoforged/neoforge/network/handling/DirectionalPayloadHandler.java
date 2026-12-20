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
