/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
