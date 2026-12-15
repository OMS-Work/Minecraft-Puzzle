/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network.handling;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Wraps a payload handler so it runs on the game's main thread. NeoForge lets mods wrap their
 * handlers when registering payloads; the enqueued task is executed on the main thread by
 * {@link IPayloadContext#enqueueWork(Runnable)}.
 */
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
